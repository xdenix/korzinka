package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.project.pokupki.data.CatalogDefaults
import ru.project.pokupki.data.CatalogProduct
import ru.project.pokupki.data.CatalogSection
import ru.project.pokupki.data.VoicePicker
import ru.project.pokupki.data.slug

class VoicePickerTest {
    private val catalog = CatalogDefaults.sections.map { (name, items) ->
        val id = slug(name)
        CatalogSection(
            id = id,
            name = name,
            products = items.map { item -> CatalogProduct("$id:${slug(item)}", item, id) },
        )
    }

    @Test
    fun picksSeveralProductsFromOnePhrase() {
        val pick = VoicePicker.pick("молоко и картофель", catalog)
        assertEquals(listOf("Молоко", "Картофель"), pick.added.map { it.name })
        assertTrue(pick.unknown.isEmpty())
    }

    @Test
    fun matchesInflectedMilkAndExactBread() {
        val pick = VoicePicker.pick("молока и хлеб белый", catalog)
        assertEquals(listOf("Молоко", "Хлеб белый"), pick.added.map { it.name })
    }

    @Test
    fun asksToClarifyBareBread() {
        val pick = VoicePicker.pick("хлеб", catalog)
        assertTrue(pick.added.isEmpty())
        assertEquals("хлеб", pick.unclear.single().word)
        assertTrue(pick.unclear.single().names.contains("Хлеб белый"))
        assertTrue(pick.unclear.single().names.contains("Хлеб чёрный"))
    }

    @Test
    fun cabbageDoesNotAlsoAddCauliflower() {
        val pick = VoicePicker.pick("цветная капуста", catalog)
        assertEquals(listOf("Цветная капуста"), pick.added.map { it.name })
    }

    @Test
    fun reportsUnknownProduct() {
        val pick = VoicePicker.pick("ананас", catalog)
        assertTrue(pick.added.isEmpty())
        assertEquals(listOf("ананас"), pick.unknown)
        assertTrue(pick.text().contains("Не нашла: ананас"))
    }

    @Test
    fun ignoresFillWordsAndStillAddsMilk() {
        val pick = VoicePicker.pick("добавь молоко пожалуйста 2 литра", catalog)
        assertEquals(listOf("Молоко"), pick.added.map { it.name })
        assertTrue(pick.unknown.isEmpty())
        assertTrue(pick.unclear.isEmpty())
    }

    @Test
    fun unclearBreadAsksToPick() {
        val pick = VoicePicker.pick("хлеб", catalog)
        assertTrue(pick.text().contains("Уточните «хлеб»"))
    }
}
