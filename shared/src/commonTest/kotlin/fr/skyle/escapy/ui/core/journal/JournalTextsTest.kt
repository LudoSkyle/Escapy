package fr.skyle.escapy.ui.core.journal

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class JournalTextsTest {

    @Test
    fun `a server time reads as the time of day of the device time zone`() {
        // 2026-12-01T20:04:07.5Z, winter time in Paris
        val atMs = 1_796_155_447_500L

        assertEquals(expected = "20:04:07", actual = timeOfDay(atMs = atMs, timeZone = TimeZone.UTC))
        assertEquals(expected = "21:04:07", actual = timeOfDay(atMs = atMs, timeZone = TimeZone.of("Europe/Paris")))
    }

    @Test
    fun `a hint reads to the minute, as a clock does`() {
        // 2026-12-01T20:04:07.5Z
        val atMs = 1_796_155_447_500L

        assertEquals(expected = "20:04", actual = timeOfDay(atMs = atMs, timeZone = TimeZone.UTC, withSeconds = false))
    }
}
