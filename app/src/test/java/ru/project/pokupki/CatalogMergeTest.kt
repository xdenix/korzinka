package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.serialization.json.Json
import ru.project.pokupki.data.CatalogExtras
import ru.project.pokupki.data.ExtraProduct
import ru.project.pokupki.data.catalogKey
import ru.project.pokupki.data.findProduct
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
    fun findsCatalogProductIgnoringCase() {
        val catalog = mergeCatalog(CatalogExtras())
        val milk = findProduct(" молоко ", catalog)
        assertEquals("Молоко", milk?.second?.name)
        assertEquals("Молочное и яйца", milk?.first?.name)
        assertNull(findProduct("ананас", catalog))
        assertNull(findProduct("   ", catalog))
    }

    @Test
    fun findsExtraProduct() {
        val catalog = mergeCatalog(CatalogExtras(products = listOf(ExtraProduct("Йод", "Прочее"))))
        assertEquals("Йод", findProduct("йод", catalog)?.second?.name)
    }

    @Test
    fun slugKeepsCyrillic() {
        assertEquals("хлеб-белый", slug("Хлеб белый"))
        assertEquals("молоко", slug("Молоко"))
        assertEquals("item", slug("   "))
        assertEquals("свекла", slug("Свёкла"))
    }

    @Test
    fun hidesBuiltinSectionAndProduct() {
        val extras = CatalogExtras(
            hiddenSections = listOf("хлеб и выпечка"),
            hiddenProducts = listOf(catalogKey("Овощи, фрукты, зелень", "Картофель")),
        )
        val catalog = mergeCatalog(extras)
        assertTrue(catalog.none { it.name.equals("Хлеб и выпечка", ignoreCase = true) })
        val veggies = catalog.first { it.name == "Овощи, фрукты, зелень" }
        assertTrue(veggies.products.none { it.name.equals("Картофель", ignoreCase = true) })
        assertTrue(veggies.products.any { it.name == "Яблоки" })
    }

    @Test
    fun renamesAndSetsUnitWithoutChangingIds() {
        val extras = CatalogExtras(
            renamedSections = mapOf("молочное и яйца" to "Молочка"),
            renamedProducts = mapOf(catalogKey("Овощи, фрукты, зелень", "Картофель") to "Картошка"),
            units = mapOf(catalogKey("Овощи, фрукты, зелень", "Картофель") to "кг"),
        )
        val catalog = mergeCatalog(extras)
        assertTrue(catalog.any { it.name == "Молочка" })
        assertTrue(catalog.none { it.name == "Молочное и яйца" })
        val veggies = catalog.first { it.name == "Овощи, фрукты, зелень" }
        val potato = veggies.products.first { it.name == "Картошка" }
        assertEquals("кг", potato.unit)
        assertEquals(slug("Овощи, фрукты, зелень"), potato.sectionId)
        assertEquals("шт", veggies.products.first { it.name == "Яблоки" }.unit)
    }

    @Test
    fun extraProductKeepsCustomUnit() {
        val extras = CatalogExtras(products = listOf(ExtraProduct("Йод", "Прочее", "фл")))
        val product = mergeCatalog(extras).first { it.name == "Прочее" }.products.first { it.name == "Йод" }
        assertTrue(product.custom)
        assertEquals("фл", product.unit)
    }

    @Test
    fun extraProductNameIsCapitalized() {
        val extras = CatalogExtras(products = listOf(ExtraProduct("йод", "Прочее")))
        val product = mergeCatalog(extras).first { it.name == "Прочее" }.products.first {
            it.name.equals("йод", ignoreCase = true)
        }
        assertEquals("Йод", product.name)
    }

    @Test
    fun oldExtrasJsonStillMerges() {
        val json = Json { ignoreUnknownKeys = true }
        val extras = json.decodeFromString<CatalogExtras>(
            """{"sections":["Аптека"],"products":[{"name":"Йод","section":"Аптека"}]}""",
        )
        val pharmacy = mergeCatalog(extras).first { it.name == "Аптека" }
        assertEquals("шт", pharmacy.products.single().unit)
        assertTrue(pharmacy.custom)
        assertTrue(extras.hiddenSections.isEmpty())
        assertTrue(extras.renamedProducts.isEmpty())
        assertTrue(extras.movedProducts.isEmpty())
    }
}
