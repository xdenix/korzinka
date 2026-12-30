package ru.project.pokupki

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.project.pokupki.data.BasketLine
import ru.project.pokupki.data.BasketLink
import ru.project.pokupki.data.CatalogDefaults
import ru.project.pokupki.data.CatalogExtras
import ru.project.pokupki.data.CatalogProduct
import ru.project.pokupki.data.ExtraProduct
import ru.project.pokupki.data.LocalStore
import ru.project.pokupki.data.RemoteUpdate
import ru.project.pokupki.data.SavedList
import ru.project.pokupki.data.SharedLine
import ru.project.pokupki.data.UpdateChecker
import ru.project.pokupki.data.UpdateResult
import ru.project.pokupki.data.VoiceOption
import ru.project.pokupki.data.VoicePicker
import ru.project.pokupki.data.capitalizeItemName
import ru.project.pokupki.data.catalogKey
import ru.project.pokupki.data.findProduct
import ru.project.pokupki.data.mergeCatalog
import ru.project.pokupki.data.slug
import java.io.File
import java.io.IOException
import java.util.UUID

class PokupkiViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LocalStore(app)
    private val extras = MutableStateFlow(store.loadExtras())
    private val lines = MutableStateFlow(store.loadBasket())
    private val saved = MutableStateFlow(store.loadLists())
    private val templateLines = MutableStateFlow(store.loadTemplate())
    private val name = MutableStateFlow(store.loadName())
    private val askGreeting = MutableStateFlow(name.value.isNotBlank())
    private val notice = MutableStateFlow<String?>(null)
    private val autoUpdate = MutableStateFlow(store.loadAutoUpdate())
    private val offer = MutableStateFlow<RemoteUpdate?>(null)
    private val updateNote = MutableStateFlow<String?>(null)
    private val updateBusy = MutableStateFlow(false)
    private val installPath = MutableStateFlow<String?>(null)
    private val voiceChoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    private var openedGeneration = -1
    private var autoChecked = false
    private var activeListId = store.loadActiveListId()
    private var draftTitle: String? = null
    private val disk = Mutex()

    val catalog = extras
        .map { mergeCatalog(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), mergeCatalog(extras.value))

    val basket = lines.asStateFlow()
    val savedLists = saved.asStateFlow()
    val template = templateLines.asStateFlow()
    val userName = name.asStateFlow()
    val greetingPending = askGreeting.asStateFlow()
    val message = notice.asStateFlow()
    val autoUpdateEnabled = autoUpdate.asStateFlow()
    val updateOffer = offer.asStateFlow()
    val updateStatus = updateNote.asStateFlow()
    val updateChecking = updateBusy.asStateFlow()
    val installRequest = installPath.asStateFlow()
    val pendingVoice = voiceChoices.asStateFlow()

    init {
        if (lines.value.isNotEmpty()) storeCurrent(lines.value)
    }

    fun setName(raw: String): String? {
        val clean = raw.trim().take(24)
        if (clean.isBlank()) return "Введите имя"
        name.value = clean
        askGreeting.value = false
        onDisk { store.saveName(clean) }
        return null
    }

    fun finishGreeting() {
        askGreeting.value = false
    }

    fun setAutoUpdate(enabled: Boolean) {
        autoUpdate.value = enabled
        onDisk { store.saveAutoUpdate(enabled) }
        if (enabled) checkForUpdate(manual = false)
    }

    fun checkOnStart() {
        if (autoChecked || !autoUpdate.value) return
        autoChecked = true
        checkForUpdate(manual = false)
    }

    fun checkForUpdate(manual: Boolean) {
        if (updateBusy.value) return
        viewModelScope.launch(Dispatchers.IO) {
            updateBusy.value = true
            if (manual) updateNote.value = "Проверяем обновления…"
            when (val result = UpdateChecker.check()) {
                UpdateResult.UpToDate -> if (manual) updateNote.value = "Установлена последняя версия"
                is UpdateResult.Available -> {
                    offer.value = result.remote
                    if (manual) updateNote.value = "Найдена версия ${result.remote.version}"
                }
                is UpdateResult.Failed -> if (manual) updateNote.value = result.message
            }
            updateBusy.value = false
        }
    }

    fun dismissUpdate() {
        offer.value = null
    }

    fun downloadUpdate() {
        val url = offer.value?.url ?: return
        if (updateBusy.value) return
        viewModelScope.launch(Dispatchers.IO) {
            updateBusy.value = true
            updateNote.value = "Скачиваем обновление…"
            try {
                val file = UpdateChecker.download(getApplication(), url)
                installPath.value = file.absolutePath
                offer.value = null
                updateNote.value = "Открываем установку"
            } catch (error: IOException) {
                updateNote.value = "Не удалось скачать обновление"
            } finally {
                updateBusy.value = false
            }
        }
    }

    fun consumeInstall() {
        installPath.value = null
    }

    fun pendingInstallFile(): File? {
        val path = installPath.value ?: return null
        return File(path).takeIf { it.exists() && it.length() > 0L }
    }

    fun startNewList() {
        activeListId = ""
        draftTitle = null
        saved.value = saved.value.filter { it.lines.isNotEmpty() }
        storeCurrent(emptyList())
    }

    fun listTitle(): String {
        draftTitle?.takeIf { it.isNotBlank() }?.let { return it }
        return saved.value.firstOrNull { it.id == activeListId }?.title.orEmpty()
    }

    fun saveCurrentList(title: String): String? {
        val clean = title.trim().take(40)
        if (clean.isBlank()) return "Введите название списка"
        draftTitle = clean
        if (lines.value.isEmpty()) {
            notice.value = "Название «$clean» задано"
            return null
        }
        storeCurrent(lines.value, clean)
        notice.value = "Список «$clean» сохранён"
        return null
    }

    fun openSaved(id: String) {
        val list = saved.value.firstOrNull { it.id == id } ?: return
        activeListId = id
        draftTitle = list.title
        storeCurrent(list.lines)
        notice.value = "Открыт список «${list.title}»"
    }

    fun deleteSaved(id: String) {
        if (id == activeListId) activeListId = ""
        val next = saved.value.filterNot { it.id == id }
        saved.value = next
        val active = activeListId
        onDisk {
            store.saveLists(next)
            store.saveActiveListId(active)
        }
    }

    fun openLink(text: String?, generation: Int) {
        if (generation == openedGeneration) return
        val link = text ?: return
        if (!BasketLink.contains(link)) return
        openedGeneration = generation
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val imported = BasketLink.decode(link).map { it.toLine() }
                withContext(Dispatchers.Main) {
                    activeListId = ""
                    draftTitle = null
                    storeCurrent(imported)
                    notice.value = "Открыта корзина из ссылки"
                }
            } catch (error: IllegalArgumentException) {
                notice.value = error.message ?: "Ссылка повреждена"
            }
        }
    }

    fun consumeMessage() {
        notice.value = null
    }

    fun report(text: String) {
        notice.value = text
    }

    fun addSpoken(phrases: List<String>) {
        val heard = phrases.map { it.trim() }.filter { it.isNotEmpty() }
        if (heard.isEmpty()) {
            notice.value = "Не расслышала"
            return
        }
        val sections = catalog.value
        var pick = VoicePicker.pick(heard.first(), sections)
        heard.drop(1).forEach { alternative ->
            if (pick.added.isNotEmpty()) return@forEach
            pick = VoicePicker.pick(alternative, sections)
        }
        pick.added.forEach { product ->
            val section = sections.firstOrNull { it.id == product.sectionId }?.name ?: return@forEach
            addToBasket(product, section)
        }
        voiceChoices.value = pick.unclear
        val summary = buildList {
            if (pick.added.isNotEmpty()) add("Добавлено: " + pick.added.joinToString(", ") { it.name })
            if (pick.unknown.isNotEmpty()) add("Не нашла: " + pick.unknown.joinToString(", "))
        }.joinToString(". ")
        if (summary.isNotBlank()) notice.value = summary
        else if (pick.unclear.isEmpty()) notice.value = pick.text()
    }

    fun chooseVoiceProduct(name: String) {
        val sections = catalog.value
        val product = sections.flatMap { it.products }.firstOrNull { it.name == name } ?: return
        val section = sections.firstOrNull { it.id == product.sectionId }?.name ?: return
        addToBasket(product, section)
        voiceChoices.value = voiceChoices.value.drop(1)
        notice.value = "Добавлено: ${product.name}"
    }

    fun skipVoiceChoice() {
        voiceChoices.value = voiceChoices.value.drop(1)
    }

    fun dismissVoiceChoices() {
        voiceChoices.value = emptyList()
    }

    fun addNamed(raw: String): String? {
        val clean = capitalizeItemName(raw.trim().take(40))
        if (clean.isBlank()) return "Введите название товара"
        val found = findProduct(clean, mergeCatalog(extras.value))
        if (found != null) {
            addToBasket(found.second, found.first.name)
            return null
        }
        val sectionName = mergeCatalog(extras.value)
            .firstOrNull { it.name.equals("Прочее", ignoreCase = true) }?.name
            ?: return "Выберите раздел"
        val error = addProduct(clean, sectionName)
        if (error != null) return error
        val created = findProduct(clean, mergeCatalog(extras.value)) ?: return "Выберите раздел"
        addToBasket(created.second, created.first.name)
        return null
    }

    fun removeChecked() {
        val removed = lines.value.count { it.checked }
        if (removed == 0) {
            notice.value = "Нет отмеченных покупок"
            return
        }
        updateLines { current -> current.filterNot { it.checked } }
        notice.value = "Удалено купленных: $removed"
    }

    fun addToBasket(product: CatalogProduct, sectionName: String) {
        updateLines { current ->
            val index = current.indexOfFirst {
                it.name.equals(product.name, ignoreCase = true) && it.sectionId == product.sectionId && !it.checked
            }
            if (index >= 0) {
                current.toMutableList().apply {
                    val line = this[index]
                    this[index] = line.copy(quantity = (line.quantity + 1).coerceAtMost(99))
                }
            } else {
                current + BasketLine(
                    id = UUID.randomUUID().toString(),
                    name = capitalizeItemName(product.name),
                    sectionId = product.sectionId,
                    sectionName = sectionName,
                    quantity = 1,
                    unit = product.unit.ifBlank { "шт" },
                )
            }
        }
    }

    fun renameLine(id: String, raw: String): String? {
        val clean = capitalizeItemName(raw.trim().take(40))
        if (clean.isBlank()) return "Введите название товара"
        if (lines.value.none { it.id == id }) return "Товар не найден"
        updateLines { current -> current.map { if (it.id == id) it.copy(name = clean) else it } }
        return null
    }

    fun setChecked(id: String, checked: Boolean) {
        updateLines { current -> current.map { if (it.id == id) it.copy(checked = checked) else it } }
    }

    fun setQuantity(id: String, quantity: Int) {
        updateLines { current ->
            current.mapNotNull { line ->
                if (line.id != id) line
                else if (quantity < 1) null
                else line.copy(quantity = quantity.coerceAtMost(99))
            }
        }
    }

    fun setUnit(id: String, unit: String) {
        val clean = unit.trim().take(12).ifBlank { "шт" }
        updateLines { current -> current.map { if (it.id == id) it.copy(unit = clean) else it } }
    }

    fun remove(id: String) {
        updateLines { current -> current.filterNot { it.id == id } }
    }

    fun addToTemplate(product: CatalogProduct, sectionName: String) {
        updateTemplate { current ->
            val index = current.indexOfFirst {
                it.name.equals(product.name, ignoreCase = true) && it.sectionId == product.sectionId
            }
            if (index >= 0) {
                current.toMutableList().apply {
                    val line = this[index]
                    this[index] = line.copy(quantity = (line.quantity + 1).coerceAtMost(99))
                }
            } else {
                current + BasketLine(
                    id = UUID.randomUUID().toString(),
                    name = capitalizeItemName(product.name),
                    sectionId = product.sectionId,
                    sectionName = sectionName,
                    quantity = 1,
                    unit = product.unit.ifBlank { "шт" },
                )
            }
        }
    }

    fun setTemplateQuantity(id: String, quantity: Int) {
        updateTemplate { current ->
            current.mapNotNull { line ->
                if (line.id != id) line
                else if (quantity < 1) null
                else line.copy(quantity = quantity.coerceAtMost(99))
            }
        }
    }

    fun setTemplateUnit(id: String, unit: String) {
        val clean = unit.trim().take(12).ifBlank { "шт" }
        updateTemplate { current -> current.map { if (it.id == id) it.copy(unit = clean) else it } }
    }

    fun removeTemplate(id: String) {
        updateTemplate { current -> current.filterNot { it.id == id } }
    }

    fun loadTemplateIntoList() {
        val source = templateLines.value
        if (source.isEmpty()) {
            notice.value = "Шаблон пуст"
            return
        }
        updateLines { current ->
            val next = current.toMutableList()
            source.forEach { item ->
                val exists = next.any {
                    it.name.equals(item.name, ignoreCase = true) && it.sectionId == item.sectionId && !it.checked
                }
                if (!exists) {
                    next += item.copy(id = UUID.randomUUID().toString(), checked = false)
                }
            }
            next
        }
        notice.value = "Шаблон загружен в список"
    }

    fun addSection(name: String): String? {
        val clean = name.trim().take(40)
        if (clean.isBlank()) return "Введите название раздела"
        val current = extras.value
        if (sectionNames(current).any { it.equals(clean, ignoreCase = true) }) {
            return "Такой раздел уже есть"
        }
        val next = current.copy(sections = current.sections + clean)
        extras.value = next
        persistExtras(next)
        return null
    }

    fun addProduct(name: String, sectionName: String, unit: String = "шт"): String? {
        val clean = capitalizeItemName(name.trim().take(40))
        if (clean.isBlank()) return "Введите название товара"
        val section = sectionName.trim()
        if (section.isBlank()) return "Выберите раздел"
        val current = extras.value
        val known = mergeCatalog(current).firstOrNull { it.name.equals(section, ignoreCase = true) }
            ?: return "Выберите раздел"
        val exists = known.products.any { it.name.equals(clean, ignoreCase = true) }
        if (exists) return "Такой товар уже есть в разделе"
        val cleanUnit = unit.trim().take(12).ifBlank { "шт" }
        val storedSection = originalSection(known.name, current)
        val next = current.copy(products = current.products + ExtraProduct(clean, storedSection, cleanUnit))
        extras.value = next
        persistExtras(next)
        return null
    }

    fun renameSection(old: String, new: String): String? {
        val clean = new.trim().take(40)
        if (clean.isBlank()) return "Введите название раздела"
        val current = extras.value
        if (mergeCatalog(current).any { !it.name.equals(old, ignoreCase = true) && it.name.equals(clean, ignoreCase = true) }) {
            return "Такой раздел уже есть"
        }
        val next = if (current.sections.any { it.equals(old, ignoreCase = true) }) {
            current.copy(
                sections = current.sections.map { if (it.equals(old, ignoreCase = true)) clean else it },
                products = current.products.map { if (it.section.equals(old, ignoreCase = true)) it.copy(section = clean) else it },
            )
        } else {
            val original = originalSection(old, current)
            current.copy(renamedSections = current.renamedSections + (original.lowercase() to clean))
        }
        extras.value = next
        persistExtras(next)
        return null
    }

    fun editProduct(section: String, oldName: String, newName: String, unit: String): String? {
        val clean = capitalizeItemName(newName.trim().take(40))
        if (clean.isBlank()) return "Введите название товара"
        val cleanUnit = unit.trim().take(12).ifBlank { "шт" }
        val current = extras.value
        val known = mergeCatalog(current).firstOrNull { it.name.equals(section, ignoreCase = true) }
            ?: return "Выберите раздел"
        if (known.products.any { !it.name.equals(oldName, ignoreCase = true) && it.name.equals(clean, ignoreCase = true) }) {
            return "Такой товар уже есть в разделе"
        }
        val originalSec = originalSection(section, current)
        val extraIndex = current.products.indexOfFirst { extra ->
            extra.name.equals(oldName, ignoreCase = true) &&
                (extra.section.equals(section, ignoreCase = true) || extra.section.equals(originalSec, ignoreCase = true))
        }
        val next = if (extraIndex >= 0) {
            current.copy(
                products = current.products.toMutableList().apply {
                    this[extraIndex] = this[extraIndex].copy(name = clean, unit = cleanUnit)
                },
            )
        } else {
            val originalItem = originalProduct(originalSec, oldName, current)
            val key = catalogKey(originalSec, originalItem)
            val names = current.renamedProducts.toMutableMap()
            if (clean.equals(originalItem, ignoreCase = true)) names.remove(key) else names[key] = clean
            current.copy(
                renamedProducts = names,
                units = current.units + (key to cleanUnit),
            )
        }
        extras.value = next
        persistExtras(next)
        return null
    }

    fun removeSection(name: String): String? {
        val clean = name.trim()
        val current = extras.value
        val next = if (current.sections.any { it.equals(clean, ignoreCase = true) }) {
            current.copy(
                sections = current.sections.filterNot { it.equals(clean, ignoreCase = true) },
                products = current.products.filterNot { it.section.equals(clean, ignoreCase = true) },
            )
        } else {
            val original = originalSection(clean, current)
            current.copy(hiddenSections = (current.hiddenSections + original.lowercase()).distinct())
        }
        extras.value = next
        persistExtras(next)
        return null
    }

    fun removeProduct(name: String, sectionName: String): String? {
        val current = extras.value
        val originalSec = originalSection(sectionName, current)
        val extraGone = current.copy(
            products = current.products.filterNot {
                it.name.equals(name, ignoreCase = true) &&
                    (it.section.equals(sectionName, ignoreCase = true) || it.section.equals(originalSec, ignoreCase = true))
            },
        )
        val next = if (extraGone.products.size != current.products.size) {
            extraGone
        } else {
            val originalItem = originalProduct(originalSec, name, current)
            current.copy(hiddenProducts = (current.hiddenProducts + catalogKey(originalSec, originalItem)).distinct())
        }
        extras.value = next
        persistExtras(next)
        return null
    }

    fun shareText(): String {
        val link = BasketLink.encode(
            lines.value.map {
                SharedLine(it.name, it.sectionName, it.quantity, it.unit, it.checked)
            },
        )
        return "Список продуктов\n$link"
    }

    private fun updateLines(transform: (List<BasketLine>) -> List<BasketLine>) {
        storeCurrent(transform(lines.value))
    }

    private fun updateTemplate(transform: (List<BasketLine>) -> List<BasketLine>) {
        val next = transform(templateLines.value).withCapitalizedNames()
        templateLines.value = next
        onDisk { store.saveTemplate(next) }
    }

    private fun storeCurrent(current: List<BasketLine>, rename: String? = null) {
        val next = current.withCapitalizedNames()
        lines.value = next
        if (next.isNotEmpty()) {
            val id = activeListId.ifBlank { UUID.randomUUID().toString().also { activeListId = it } }
            val existing = saved.value.firstOrNull { it.id == id }
            val title = rename?.trim()?.take(40)?.ifBlank { null }
                ?: existing?.title
                ?: draftTitle?.takeIf { it.isNotBlank() }
                ?: nextListTitle()
            draftTitle = title
            saved.value = listOf(SavedList(id, title, next)) + saved.value.filterNot { it.id == id }
        } else if (activeListId.isNotBlank()) {
            val id = activeListId
            val existing = saved.value.firstOrNull { it.id == id }
            if (existing != null) {
                val title = rename?.trim()?.take(40)?.ifBlank { null } ?: existing.title
                draftTitle = title
                saved.value = listOf(existing.copy(title = title, lines = next)) + saved.value.filterNot { it.id == id }
            }
        }
        val lists = saved.value
        val active = activeListId
        onDisk {
            store.saveBasket(next)
            store.saveLists(lists)
            store.saveActiveListId(active)
        }
    }

    private fun nextListTitle(): String {
        val used = saved.value.map { it.title }.toSet()
        if ("Список продуктов" !in used) return "Список продуктов"
        var number = 2
        while ("Список продуктов $number" in used) number += 1
        return "Список продуктов $number"
    }

    private fun persistExtras(value: CatalogExtras) {
        onDisk { store.saveExtras(value) }
    }

    private fun onDisk(block: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            disk.withLock { block() }
        }
    }

    private fun sectionNames(extras: CatalogExtras): List<String> =
        CatalogDefaults.sections.map { it.first } + extras.sections

    private fun originalSection(display: String, extras: CatalogExtras): String {
        extras.renamedSections.entries.firstOrNull { it.value.equals(display, ignoreCase = true) }?.let { return it.key }
        CatalogDefaults.sections.map { it.first }.firstOrNull { it.equals(display, ignoreCase = true) }?.let { return it }
        extras.sections.firstOrNull { it.equals(display, ignoreCase = true) }?.let { return it }
        return display
    }

    private fun originalProduct(originalSection: String, display: String, extras: CatalogExtras): String {
        val prefix = "${originalSection.lowercase()}|"
        extras.renamedProducts.entries.firstOrNull {
            it.key.startsWith(prefix) && it.value.equals(display, ignoreCase = true)
        }?.let { return it.key.substringAfter("|") }
        return display
    }
}

private fun SharedLine.toLine(): BasketLine = BasketLine(
    id = UUID.randomUUID().toString(),
    name = capitalizeItemName(name),
    sectionId = slug(category),
    sectionName = category,
    quantity = quantity,
    unit = unit,
    checked = checked,
)

private fun List<BasketLine>.withCapitalizedNames(): List<BasketLine> = map { line ->
    val capped = capitalizeItemName(line.name)
    if (capped == line.name) line else line.copy(name = capped)
}
