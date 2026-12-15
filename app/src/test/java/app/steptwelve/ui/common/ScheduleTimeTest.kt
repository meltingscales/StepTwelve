package app.steptwelve.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleTimeTest {
    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 12, 15, 14, 20, 0, 0, zone)
    private fun millis(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun `new schedule starts tomorrow at the next whole hour`() {
        assertEquals(millis(16, 15), initialTime(null, now))
    }

    @Test fun `future suggestion is kept as is`() {
        assertEquals(millis(22, 19), initialTime(millis(22, 19), now))
    }

    @Test fun `past time moves to the next day it is still ahead, keeping the time of day`() {
        assertEquals(millis(15, 19), initialTime(millis(12, 19), now))
        assertEquals(millis(16, 9), initialTime(millis(12, 9), now))
    }

    @Test fun `text message phrase names the day plainly`() {
        val today = LocalDate.of(2026, 12, 15)
        fun phrase(day: Int) = Format.whenPhrase(
            ZonedDateTime.of(2026, 12, day, 19, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli(), today,
        )
        assertTrue(phrase(15).startsWith("today at "))
        assertTrue(phrase(16).startsWith("tomorrow at "))
        assertTrue(phrase(18).startsWith("on Friday at "))
        assertTrue(phrase(28).startsWith("on Mon, Dec 28 at "))
    }
}
