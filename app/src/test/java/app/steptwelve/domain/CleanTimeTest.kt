package app.steptwelve.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CleanTimeTest {
    private val today = LocalDate.of(2026, 12, 15)

    private fun of(start: LocalDate) = CleanTime.of(start, today)!!

    @Test fun `future date has no clean time`() = assertNull(CleanTime.of(today.plusDays(1), today))

    @Test fun `day zero`() {
        val ct = of(today)
        assertEquals(0, ct.totalDays)
        assertEquals("Today", CleanTime.describe(ct.period))
        assertEquals("24 hours", ct.nextMilestone.label)
        assertEquals(1, ct.nextMilestone.daysAway)
    }

    @Test fun `total days and calendar breakdown`() {
        val ct = of(LocalDate.of(2025, 10, 12))
        assertEquals(429, ct.totalDays)
        assertEquals("1 year, 2 months, 3 days", CleanTime.describe(ct.period))
        assertEquals("18 months", ct.nextMilestone.label)
        assertEquals(LocalDate.of(2027, 4, 12), ct.nextMilestone.date)
    }

    @Test fun `zero parts are left out and singulars read right`() {
        assertEquals("1 month", CleanTime.describe(of(today.minusMonths(1)).period))
        assertEquals("2 years, 1 day", CleanTime.describe(of(today.minusYears(2).minusDays(1)).period))
    }

    @Test fun `reaching a milestone today moves to the next one`() {
        assertEquals("60 days", of(today.minusDays(30)).nextMilestone.label)
        assertEquals("9 months", of(today.minusMonths(6)).nextMilestone.label)
        assertEquals("2 years", of(today.minusMonths(18)).nextMilestone.label)
        assertEquals("11 years", of(today.minusYears(10)).nextMilestone.label)
    }
}
