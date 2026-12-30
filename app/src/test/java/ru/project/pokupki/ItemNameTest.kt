package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.project.pokupki.data.BasketLine
import ru.project.pokupki.data.BasketLink
import ru.project.pokupki.data.SharedLine
import ru.project.pokupki.data.capitalizeItemName
import ru.project.pokupki.data.slug

class ItemNameTest {
    @Test
    fun capitalizesFirstLetterAndTrims() {
        assertEquals("Молоко", capitalizeItemName("молоко"))
        assertEquals("Молоко", capitalizeItemName("  молоко  "))
        assertEquals("Хлеб белый", capitalizeItemName("хлеб белый"))
        assertEquals("Молоко", capitalizeItemName("Молоко"))
        assertEquals("Ёлка", capitalizeItemName("ёлка"))
        assertEquals("USB-кабель", capitalizeItemName("USB-кабель"))
        assertEquals("", capitalizeItemName("   "))
    }

    @Test
    fun sharedLinkRoundTripKeepsCapitalizedName() {
        val link = BasketLink.encode(listOf(SharedLine("молоко", "Молочное и яйца")))
        val decoded = BasketLink.decode(link)
        assertEquals("молоко", decoded.single().name)
        assertEquals("Молоко", capitalizeItemName(decoded.single().name))
    }

    @Test
    fun basketLineKeepsUncheckedWhenRenamed() {
        val line = BasketLine(
            id = "1",
            name = "Молоко",
            sectionId = "молочное",
            sectionName = "Молочное и яйца",
            checked = false,
        )
        val renamed = line.copy(name = capitalizeItemName("кефир"))
        assertEquals("Кефир", renamed.name)
        assertEquals(false, renamed.checked)
        assertEquals("1", renamed.id)
    }

    @Test
    fun basketLineMovesSectionKeepingRest() {
        val line = BasketLine(
            id = "1",
            name = "Молоко",
            sectionId = "molochnoe-i-iaitsa",
            sectionName = "Молочное и яйца",
            quantity = 2,
            unit = "л",
            checked = true,
        )
        val moved = moveBasketLine(line, slug("Прочее"), "Прочее")
        assertEquals("Прочее", moved.sectionName)
        assertEquals(slug("Прочее"), moved.sectionId)
        assertEquals("Молоко", moved.name)
        assertEquals(2, moved.quantity)
        assertEquals("л", moved.unit)
        assertEquals(true, moved.checked)
        assertEquals("1", moved.id)
    }
}
