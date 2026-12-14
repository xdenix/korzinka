package ru.project.pokupki.data

import android.content.Context
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File

class LocalStore(context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }
    private val basketFile = File(context.filesDir, "basket.json")
    private val extrasFile = File(context.filesDir, "catalog-extras.json")
    private val listsFile = File(context.filesDir, "saved-lists.json")
    private val profileFile = File(context.filesDir, "profile.txt")
    private val autoUpdateFile = File(context.filesDir, "auto-update.txt")
    private val activeListFile = File(context.filesDir, "active-list.txt")
    private val templateFile = File(context.filesDir, "template.json")

    fun loadBasket(): List<BasketLine> = read(basketFile, emptyList())

    fun saveBasket(lines: List<BasketLine>) {
        basketFile.writeText(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(BasketLine.serializer()), lines))
    }

    fun loadExtras(): CatalogExtras = read(extrasFile, CatalogExtras())

    fun saveExtras(extras: CatalogExtras) {
        extrasFile.writeText(json.encodeToString(CatalogExtras.serializer(), extras))
    }

    fun loadName(): String = if (profileFile.exists()) profileFile.readText().trim() else ""

    fun saveName(name: String) {
        profileFile.writeText(name.trim())
    }

    fun loadAutoUpdate(): Boolean = if (autoUpdateFile.exists()) autoUpdateFile.readText().trim() != "0" else true

    fun saveAutoUpdate(enabled: Boolean) {
        autoUpdateFile.writeText(if (enabled) "1" else "0")
    }

    fun loadActiveListId(): String = if (activeListFile.exists()) activeListFile.readText().trim() else ""

    fun saveActiveListId(id: String) {
        if (id.isBlank()) activeListFile.delete() else activeListFile.writeText(id)
    }

    fun loadTemplate(): List<BasketLine> = read(templateFile, emptyList())

    fun saveTemplate(lines: List<BasketLine>) {
        templateFile.writeText(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(BasketLine.serializer()), lines))
    }

    fun loadLists(): List<SavedList> = read(listsFile, emptyList())

    fun saveLists(lists: List<SavedList>) {
        listsFile.writeText(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(SavedList.serializer()), lists))
    }

    private inline fun <reified T> read(file: File, fallback: T): T {
        if (!file.exists()) return fallback
        return try {
            json.decodeFromString(file.readText())
        } catch (error: SerializationException) {
            fallback
        } catch (error: IllegalArgumentException) {
            fallback
        }
    }
}
