package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.project.pokupki.data.CatalogExtras
import ru.project.pokupki.data.ExtraProduct
import ru.project.pokupki.data.applyProductEdit
import ru.project.pokupki.data.applyProductRemove
import ru.project.pokupki.data.applySectionRemove
import ru.project.pokupki.data.mergeCatalog
import ru.project.pokupki.data.slug

class CatalogEditTest {
    private val veggies = "Овощи, фрукты, зелень"
    private val grocery = "Бакалея и консервы"
    private val bread = "Хлеб и выпечка"
    private val dairy = "Молочное и яйца"

    @Test
    fun movesBuiltinToAnotherSection() {
        val extras = edit(CatalogExtras(), veggies, grocery, "Картофель", unit = "кг")
        val catalog = mergeCatalog(extras)
        val source = catalog.first { it.name == veggies }
        val dest = catalog.first { it.name == grocery }
        assertTrue(source.products.none { it.name == "Картофель" })
        val potato = dest.products.first { it.name == "Картофель" }
        assertEquals("кг", potato.unit)
        assertEquals(slug(grocery), potato.sectionId)
        assertFalse(potato.custom)
        assertTrue(source.products.any { it.name == "Яблоки" })
    }

    @Test
    fun movesBuiltinBackHome() {
        val moved = edit(CatalogExtras(), veggies, grocery, "Картофель")
        val home = edit(moved, grocery, veggies, "Картофель")
        val catalog = mergeCatalog(home)
        assertTrue(home.movedProducts.isEmpty())
        assertTrue(catalog.first { it.name == veggies }.products.any { it.name == "Картофель" })
        assertTrue(catalog.first { it.name == grocery }.products.none { it.name == "Картофель" })
    }

    @Test
    fun hopsThroughThirdSection() {
        val extras = edit(
            edit(CatalogExtras(), veggies, grocery, "Картофель"),
            grocery,
            bread,
            "Картофель",
        )
        val catalog = mergeCatalog(extras)
        assertTrue(catalog.first { it.name == veggies }.products.none { it.name == "Картофель" })
        assertTrue(catalog.first { it.name == grocery }.products.none { it.name == "Картофель" })
        assertTrue(catalog.first { it.name == bread }.products.any { it.name == "Картофель" })
    }

    @Test
    fun sameSectionRenameAndUnitStillWork() {
        val extras = edit(CatalogExtras(), veggies, veggies, "Картофель", "Картошка", "кг")
        val potato = mergeCatalog(extras).first { it.name == veggies }.products.first { it.name == "Картошка" }
        assertEquals("кг", potato.unit)
        assertEquals(slug(veggies), potato.sectionId)
        assertTrue(extras.movedProducts.isEmpty())
    }

    @Test
    fun extraMovesAndStaysCustom() {
        val start = CatalogExtras(
            sections = listOf("Аптека"),
            products = listOf(ExtraProduct("Мята", veggies, "пуч")),
        )
        val extras = edit(start, veggies, "Аптека", "Мята", unit = "пуч")
        val catalog = mergeCatalog(extras)
        assertTrue(catalog.first { it.name == veggies }.products.none { it.name.equals("Мята", ignoreCase = true) })
        val mint = catalog.first { it.name == "Аптека" }.products.first { it.name == "Мята" }
        assertTrue(mint.custom)
        assertEquals("пуч", mint.unit)
    }

    @Test
    fun rejectsNameClashInDestination() {
        val start = CatalogExtras(products = listOf(ExtraProduct("Картофель", bread)))
        val result = applyProductEdit(start, veggies, bread, "Картофель", "Картофель", "шт")
        assertEquals("Такой товар уже есть в разделе", result.error)
        assertNull(result.extras)
    }

    @Test
    fun renameAndMoveTogether() {
        val extras = edit(CatalogExtras(), veggies, grocery, "Картофель", "Картошка", "кг")
        val dest = mergeCatalog(extras).first { it.name == grocery }
        val potato = dest.products.first { it.name == "Картошка" }
        assertEquals("кг", potato.unit)
        assertTrue(mergeCatalog(extras).first { it.name == veggies }.products.none { it.name == "Картофель" })
    }

    @Test
    fun movesIntoRenamedSection() {
        val start = CatalogExtras(renamedSections = mapOf("молочное и яйца" to "Молочка"))
        val extras = edit(start, veggies, "Молочка", "Картофель")
        val catalog = mergeCatalog(extras)
        assertTrue(catalog.first { it.name == "Молочка" }.products.any { it.name == "Картофель" })
        assertTrue(catalog.first { it.name == veggies }.products.none { it.name == "Картофель" })
    }

    @Test
    fun deleteMovedProductHidesOriginal() {
        val moved = edit(CatalogExtras(), veggies, grocery, "Картофель")
        val gone = applyProductRemove(moved, "Картофель", grocery)
        val catalog = mergeCatalog(gone)
        assertTrue(catalog.first { it.name == veggies }.products.none { it.name == "Картофель" })
        assertTrue(catalog.first { it.name == grocery }.products.none { it.name == "Картофель" })
        assertTrue(gone.movedProducts.isEmpty())
    }

    @Test
    fun deletingCustomDestinationRestoresBuiltin() {
        val start = CatalogExtras(sections = listOf("Аптека"))
        val moved = edit(start, veggies, "Аптека", "Картофель")
        val restored = applySectionRemove(moved, "Аптека")
        val catalog = mergeCatalog(restored)
        assertTrue(catalog.none { it.name == "Аптека" })
        assertTrue(catalog.first { it.name == veggies }.products.any { it.name == "Картофель" })
        assertTrue(restored.movedProducts.isEmpty())
    }

    @Test
    fun blankNameIsRejected() {
        val result = applyProductEdit(CatalogExtras(), veggies, grocery, "Картофель", "   ", "шт")
        assertEquals("Введите название товара", result.error)
    }

    @Test
    fun unknownSectionIsRejected() {
        val result = applyProductEdit(CatalogExtras(), veggies, "Нет такого", "Картофель", "Картофель", "шт")
        assertEquals("Выберите раздел", result.error)
    }

    private fun edit(
        extras: CatalogExtras,
        from: String,
        to: String,
        old: String,
        new: String = old,
        unit: String = "шт",
    ): CatalogExtras {
        val result = applyProductEdit(extras, from, to, old, new, unit)
        assertNull(result.error)
        assertNotNull(result.extras)
        return result.extras!!
    }
}
