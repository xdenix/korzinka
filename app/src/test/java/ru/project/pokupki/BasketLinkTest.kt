package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.project.pokupki.data.BasketLink
import ru.project.pokupki.data.SharedLine

class BasketLinkTest {
    @Test
    fun roundTripKeepsCyrillicQuantityAndChecked() {
        val lines = listOf(
            SharedLine("Молоко", "Молочное и яйца", 2, "л", false),
            SharedLine("Хлеб", "Хлеб и выпечка", 1, "шт", true),
        )
        val link = BasketLink.encode(lines)
        val text = "Список продуктов\n$link"
        val decoded = BasketLink.decode(text)
        assertEquals(lines, decoded)
        assertTrue(link.startsWith("https://xdenix.github.io/korzinka/b/"))
        assertTrue(!link.contains("Молоко"))
        val old = "pokupki://basket?d=" + link.substringAfterLast("/")
        assertEquals(lines, BasketLink.decode(old))
    }
}
