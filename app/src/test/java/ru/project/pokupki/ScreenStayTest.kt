package ru.project.pokupki

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenStayTest {
    @Test
    fun tenMinutesThenReleases() {
        assertEquals(600_000L, ScreenStay.DURATION_MS)
        val start = 1_000L
        assertTrue(ScreenStay.holdsAt(start, start))
        assertTrue(ScreenStay.holdsAt(start, start + 9 * 60 * 1000L))
        assertTrue(ScreenStay.holdsAt(start, start + ScreenStay.DURATION_MS - 1))
        assertFalse(ScreenStay.holdsAt(start, start + ScreenStay.DURATION_MS))
        assertFalse(ScreenStay.holdsAt(start, start + 11 * 60 * 1000L))
    }
}
