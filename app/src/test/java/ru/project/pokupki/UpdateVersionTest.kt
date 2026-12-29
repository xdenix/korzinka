package ru.project.pokupki

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.project.pokupki.data.isNewer

class UpdateVersionTest {
    @Test
    fun comparesDottedVersions() {
        assertTrue(isNewer("1.10", "1.9"))
        assertFalse(isNewer("1.9", "1.10"))
        assertFalse(isNewer("1.11", "1.11"))
        assertTrue(isNewer("2.0", "1.11"))
    }
}
