package ru.project.pokupki.data

import java.util.Locale

object CatalogDefaults {
    val sections: List<Pair<String, List<String>>> = listOf(
        "Овощи, фрукты, зелень" to listOf(
            "Картофель", "Морковь", "Лук", "Чеснок", "Капуста", "Свёкла", "Огурцы", "Помидоры",
            "Перец", "Кабачки", "Баклажаны", "Тыква", "Брокколи", "Цветная капуста", "Салат",
            "Зелень", "Яблоки", "Бананы", "Апельсины", "Мандарины", "Лимоны", "Груши", "Виноград",
            "Ягоды", "Грибы", "Авокадо",
        ),
        "Хлеб и выпечка" to listOf(
            "Хлеб белый", "Хлеб чёрный", "Батон", "Багет", "Лаваш", "Лепёшка", "Булочки", "Сушки",
            "Баранки", "Хлебцы",
        ),
        "Молочное и яйца" to listOf(
            "Молоко", "Кефир", "Ряженка", "Сметана", "Творог", "Йогурт", "Сыр", "Масло сливочное",
            "Сливки", "Яйца",
        ),
        "Мясо, птица, рыба" to listOf(
            "Курица", "Индейка", "Говядина", "Свинина", "Фарш", "Колбаса", "Сосиски", "Ветчина",
            "Бекон", "Пельмени", "Рыба", "Сельдь", "Креветки", "Консервы рыбные",
        ),
        "Бакалея и консервы" to listOf(
            "Гречка", "Рис", "Овсянка", "Пшено", "Перловка", "Макароны", "Мука", "Сахар", "Соль",
            "Масло подсолнечное", "Масло оливковое", "Уксус", "Томатная паста",
            "Консервированные помидоры", "Горошек", "Кукуруза", "Фасоль", "Тушёнка", "Соусы",
            "Майонез", "Кетчуп", "Специи", "Лавровый лист",
        ),
        "Заморозка" to listOf(
            "Овощная смесь", "Ягоды замороженные", "Мороженое", "Пельмени замороженные",
            "Рыба замороженная", "Тесто", "Картофель фри", "Пицца",
        ),
        "Напитки" to listOf(
            "Вода", "Сок", "Морс", "Газировка", "Квас", "Сок томатный",
        ),
        "Чай, кофе, сладкое" to listOf(
            "Чай", "Кофе", "Какао", "Печенье", "Пряники", "Вафли", "Конфеты", "Шоколад", "Зефир",
            "Халва", "Варенье", "Мёд", "Торт", "Пирожное",
        ),
        "Бытовая химия" to listOf(
            "Средство для посуды", "Порошок", "Гель для стирки", "Кондиционер для белья", "Губки",
            "Тряпки", "Мешки для мусора", "Средство для пола", "Средство для стёкол", "Освежитель",
            "Фольга", "Пищевая плёнка", "Пакеты", "Бумажные полотенца",
        ),
        "Гигиена" to listOf(
            "Туалетная бумага", "Зубная паста", "Зубная щётка", "Мыло", "Гель для душа", "Шампунь",
            "Бальзам", "Дезодорант", "Прокладки", "Ватные диски", "Салфетки", "Крем",
        ),
        "Детское" to listOf(
            "Подгузники", "Детское питание", "Детское пюре", "Смесь", "Влажные салфетки",
            "Детский шампунь",
        ),
        "Для дома" to listOf(
            "Лампочки", "Батарейки", "Спички", "Свечи", "Клей", "Губка для обуви",
        ),
        "Прочее" to listOf(
            "Корм для животных", "Наполнитель",
        ),
    )

    fun builtin(): List<CatalogSection> = mergeCatalog(CatalogExtras())
}

fun catalogKey(section: String, name: String): String =
    "${section.trim().lowercase()}|${name.trim().lowercase()}"

fun mergeCatalog(extras: CatalogExtras): List<CatalogSection> {
    val builtin = CatalogDefaults.sections.map { it.first }
    val hiddenSections = extras.hiddenSections.map { it.lowercase() }.toSet()
    val hiddenProducts = extras.hiddenProducts.map { it.lowercase() }.toSet()
    val order = builtin.toMutableList()
    extras.sections.forEach { name ->
        if (order.none { it.equals(name, ignoreCase = true) }) order += name
    }
    val products = CatalogDefaults.sections.associate { (section, items) ->
        section.lowercase() to items.toMutableList()
    }.toMutableMap()
    extras.sections.forEach { name -> products.putIfAbsent(name.lowercase(), mutableListOf()) }
    extras.products.forEach { extra ->
        val attached = extras.renamedSections.entries
            .firstOrNull { it.value.equals(extra.section, ignoreCase = true) }?.key
            ?: extra.section
        val key = attached.lowercase()
        val list = products.getOrPut(key) { mutableListOf() }
        if (order.none { it.equals(extra.section, ignoreCase = true) || it.lowercase() == key }) {
            order += extra.section
        }
        if (list.none { it.equals(extra.name, ignoreCase = true) }) list += extra.name
    }
    return order.mapNotNull { original ->
        if (original.lowercase() in hiddenSections) return@mapNotNull null
        val displaySection = extras.renamedSections[original.lowercase()] ?: original
        val id = slug(original)
        val items = products[original.lowercase()].orEmpty()
        val customSection = builtin.none { it.equals(original, ignoreCase = true) }
        CatalogSection(
            id = id,
            name = displaySection,
            custom = customSection,
            products = items.mapNotNull { originalItem ->
                val pkey = catalogKey(original, originalItem)
                if (pkey in hiddenProducts) return@mapNotNull null
                if (extras.movedProducts.containsKey(pkey)) return@mapNotNull null
                val displayItem = extras.renamedProducts[pkey] ?: originalItem
                val extra = extras.products.firstOrNull {
                    it.name.equals(originalItem, ignoreCase = true) &&
                        (it.section.equals(original, ignoreCase = true) || it.section.equals(displaySection, ignoreCase = true))
                }
                val unit = extras.units[pkey] ?: extra?.unit?.ifBlank { null } ?: "шт"
                CatalogProduct(
                    id = "$id:${slug(originalItem)}",
                    name = capitalizeItemName(displayItem),
                    sectionId = id,
                    custom = extra != null,
                    unit = unit,
                )
            } + movedIntoSection(original, id, extras, hiddenProducts),
        )
    }
}

private fun movedIntoSection(
    destOriginal: String,
    destId: String,
    extras: CatalogExtras,
    hiddenProducts: Set<String>,
): List<CatalogProduct> = extras.movedProducts.mapNotNull { (key, dest) ->
    if (!dest.equals(destOriginal, ignoreCase = true)) return@mapNotNull null
    if (key in hiddenProducts) return@mapNotNull null
    val origSecLower = key.substringBefore("|")
    if (origSecLower == destOriginal.lowercase()) return@mapNotNull null
    val origNameLower = key.substringAfter("|")
    val origItem = CatalogDefaults.sections
        .firstOrNull { it.first.lowercase() == origSecLower }
        ?.second
        ?.firstOrNull { it.lowercase() == origNameLower }
        ?: origNameLower
    val displayItem = extras.renamedProducts[key] ?: origItem
    CatalogProduct(
        id = "$destId:${slug(origItem)}",
        name = capitalizeItemName(displayItem),
        sectionId = destId,
        unit = extras.units[key] ?: "шт",
    )
}

fun findProduct(name: String, sections: List<CatalogSection>): Pair<CatalogSection, CatalogProduct>? {
    val clean = name.trim()
    if (clean.isBlank()) return null
    return sections.asSequence()
        .flatMap { section -> section.products.map { section to it } }
        .firstOrNull { it.second.name.equals(clean, ignoreCase = true) }
}

fun slug(value: String): String =
    value.trim().lowercase()
        .replace('ё', 'е')
        .replace(Regex("[^a-zа-я0-9]+"), "-")
        .trim('-')
        .ifBlank { "item" }

private val itemLocale = Locale.forLanguageTag("ru")

fun capitalizeItemName(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return clean
    return clean.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(itemLocale) else ch.toString()
    }
}

data class CatalogEdit(
    val extras: CatalogExtras? = null,
    val error: String? = null,
)

fun originalSection(display: String, extras: CatalogExtras): String {
    extras.renamedSections.entries.firstOrNull { it.value.equals(display, ignoreCase = true) }?.let { return it.key }
    CatalogDefaults.sections.map { it.first }.firstOrNull { it.equals(display, ignoreCase = true) }?.let { return it }
    extras.sections.firstOrNull { it.equals(display, ignoreCase = true) }?.let { return it }
    return display
}

fun originalProduct(originalSection: String, display: String, extras: CatalogExtras): String {
    val prefix = "${originalSection.lowercase()}|"
    extras.renamedProducts.entries.firstOrNull {
        it.key.startsWith(prefix) && it.value.equals(display, ignoreCase = true)
    }?.let { return it.key.substringAfter("|") }
    return display
}

fun applyProductEdit(
    extras: CatalogExtras,
    oldSection: String,
    newSection: String,
    oldName: String,
    newName: String,
    unit: String,
): CatalogEdit {
    val clean = capitalizeItemName(newName.trim().take(40))
    if (clean.isBlank()) return CatalogEdit(error = "Введите название товара")
    val cleanUnit = unit.trim().take(12).ifBlank { "шт" }
    val catalog = mergeCatalog(extras)
    val source = catalog.firstOrNull { it.name.equals(oldSection.trim(), ignoreCase = true) }
        ?: return CatalogEdit(error = "Товар не найден")
    if (source.products.none { it.name.equals(oldName, ignoreCase = true) }) {
        return CatalogEdit(error = "Товар не найден")
    }
    val dest = catalog.firstOrNull { it.name.equals(newSection.trim(), ignoreCase = true) }
        ?: return CatalogEdit(error = "Выберите раздел")
    val sameSection = source.name.equals(dest.name, ignoreCase = true)
    val clash = dest.products.any { product ->
        val self = sameSection && product.name.equals(oldName, ignoreCase = true)
        !self && product.name.equals(clean, ignoreCase = true)
    }
    if (clash) return CatalogEdit(error = "Такой товар уже есть в разделе")
    val sourceOriginal = originalSection(source.name, extras)
    val destOriginal = originalSection(dest.name, extras)
    val extraIndex = extras.products.indexOfFirst { extra ->
        extra.name.equals(oldName, ignoreCase = true) &&
            (extra.section.equals(oldSection, ignoreCase = true) || extra.section.equals(sourceOriginal, ignoreCase = true))
    }
    if (extraIndex >= 0) {
        val next = extras.products.toMutableList()
        next[extraIndex] = next[extraIndex].copy(name = clean, unit = cleanUnit, section = destOriginal)
        return CatalogEdit(extras = extras.copy(products = next))
    }
    val key = builtinKeyFor(source.name, oldName, extras)
        ?: catalogKey(sourceOriginal, originalProduct(sourceOriginal, oldName, extras))
    val home = key.substringBefore("|")
    val originalItem = displayNameForKey(key, CatalogExtras())
    val names = extras.renamedProducts.toMutableMap()
    if (clean.equals(originalItem, ignoreCase = true)) names.remove(key) else names[key] = clean
    val moved = extras.movedProducts.toMutableMap()
    if (destOriginal.equals(home, ignoreCase = true)) moved.remove(key) else moved[key] = destOriginal
    return CatalogEdit(
        extras = extras.copy(
            renamedProducts = names,
            units = extras.units + (key to cleanUnit),
            movedProducts = moved,
        ),
    )
}

fun applyProductRemove(extras: CatalogExtras, name: String, sectionName: String): CatalogExtras {
    val originalSec = originalSection(sectionName, extras)
    val extraGone = extras.copy(
        products = extras.products.filterNot {
            it.name.equals(name, ignoreCase = true) &&
                (it.section.equals(sectionName, ignoreCase = true) || it.section.equals(originalSec, ignoreCase = true))
        },
    )
    if (extraGone.products.size != extras.products.size) return extraGone
    val key = builtinKeyFor(sectionName, name, extras)
        ?: catalogKey(originalSec, originalProduct(originalSec, name, extras))
    return extras.copy(
        hiddenProducts = (extras.hiddenProducts + key).distinct(),
        movedProducts = extras.movedProducts - key,
    )
}

fun applySectionRemove(extras: CatalogExtras, name: String): CatalogExtras {
    val clean = name.trim()
    return if (extras.sections.any { it.equals(clean, ignoreCase = true) }) {
        extras.copy(
            sections = extras.sections.filterNot { it.equals(clean, ignoreCase = true) },
            products = extras.products.filterNot { it.section.equals(clean, ignoreCase = true) },
            movedProducts = extras.movedProducts.filterValues { !it.equals(clean, ignoreCase = true) },
        )
    } else {
        val original = originalSection(clean, extras)
        extras.copy(
            hiddenSections = (extras.hiddenSections + original.lowercase()).distinct(),
            movedProducts = extras.movedProducts.filterValues { !it.equals(original, ignoreCase = true) },
        )
    }
}

internal fun builtinKeyFor(sectionDisplay: String, nameDisplay: String, extras: CatalogExtras): String? {
    val sectionOriginal = originalSection(sectionDisplay, extras)
    extras.movedProducts.entries.firstOrNull { (key, dest) ->
        dest.equals(sectionOriginal, ignoreCase = true) &&
            displayNameForKey(key, extras).equals(nameDisplay, ignoreCase = true)
    }?.let { return it.key }
    val origName = originalProduct(sectionOriginal, nameDisplay, extras)
    val key = catalogKey(sectionOriginal, origName)
    val builtins = CatalogDefaults.sections
        .firstOrNull { it.first.equals(sectionOriginal, ignoreCase = true) }
        ?.second
        .orEmpty()
    if (builtins.any { it.equals(origName, ignoreCase = true) }) return key
    return null
}

private fun displayNameForKey(key: String, extras: CatalogExtras): String {
    extras.renamedProducts[key]?.let { return it }
    val sectionLower = key.substringBefore("|")
    val nameLower = key.substringAfter("|")
    CatalogDefaults.sections.firstOrNull { it.first.lowercase() == sectionLower }
        ?.second
        ?.firstOrNull { it.lowercase() == nameLower }
        ?.let { return it }
    return nameLower
}
