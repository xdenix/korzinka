package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.project.pokupki.data.CatalogExtras
import ru.project.pokupki.data.ExtraProduct
import ru.project.pokupki.data.mergeCatalog
import ru.project.pokupki.data.slug

class CatalogMergeTest {
    @Test
    fun marksExtraSectionAndProductCustom() {
        val extras = CatalogExtras(
            sections = listOf("Аптека"),
            products = listOf(
                ExtraProduct("Йод", "Аптека"),
                ExtraProduct("Мята", "Овощи, фрукты, зелень"),
            ),
        )
        val catalog = mergeCatalog(extras)
        val pharmacy = catalog.first { it.name == "Аптека" }
        assertTrue(pharmacy.custom)
        assertTrue(pharmacy.products.single { it.name == "Йод" }.custom)
        val veggies = catalog.first { it.name == "Овощи, фрукты, зелень" }
        assertFalse(veggies.custom)
        assertTrue(veggies.products.first { it.name == "Мята" }.custom)
        assertFalse(veggies.products.first { it.name == "Картофель" }.custom)
    }

    @Test
    fun slugKeepsCyrillic() {
        assertEquals("хлеб-белый", slug("Хлеб белый"))
        assertEquals("молоко", slug("Молоко"))
        assertEquals("item", slug("   "))
        assertEquals("свекла", slug("Свёкла"))
    }
}
