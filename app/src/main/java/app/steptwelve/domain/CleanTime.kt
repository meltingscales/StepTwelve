package app.steptwelve.domain

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/** Clean time from a sobriety date, counted in calendar days. The sobriety date itself is day 0. */
data class CleanTime(
    val totalDays: Long,
    val period: Period,
    val nextMilestone: Milestone,
) {
    data class Milestone(val label: String, val date: LocalDate, val daysAway: Long)

    companion object {
        /** Null when [sobrietyDate] is after [today]. */
        fun of(sobrietyDate: LocalDate, today: LocalDate): CleanTime? {
            if (sobrietyDate.isAfter(today)) return null
            return CleanTime(
                totalDays = ChronoUnit.DAYS.between(sobrietyDate, today),
                period = Period.between(sobrietyDate, today),
                nextMilestone = nextMilestone(sobrietyDate, today),
            )
        }

        /** The common chip milestones: 24 hours, 30/60/90 days, 6 and 9 months, 1 year, 18 months, then every year. */
        private fun nextMilestone(start: LocalDate, today: LocalDate): Milestone {
            val early = sequenceOf(
                "24 hours" to start.plusDays(1),
                "30 days" to start.plusDays(30),
                "60 days" to start.plusDays(60),
                "90 days" to start.plusDays(90),
                "6 months" to start.plusMonths(6),
                "9 months" to start.plusMonths(9),
                "1 year" to start.plusYears(1),
                "18 months" to start.plusMonths(18),
            )
            val yearly = generateSequence(2L) { it + 1 }.map { "$it years" to start.plusYears(it) }
            val (label, date) = (early + yearly).first { it.second.isAfter(today) }
            return Milestone(label, date, ChronoUnit.DAYS.between(today, date))
        }

        /** "1 year, 2 months, 3 days"; zero parts are left out, and day 0 reads "Today". */
        fun describe(period: Period): String {
            val parts = listOfNotNull(
                plural(period.years, "year"),
                plural(period.months, "month"),
                plural(period.days, "day"),
            )
            return if (parts.isEmpty()) "Today" else parts.joinToString(", ")
        }

        private fun plural(n: Int, unit: String) = when (n) {
            0 -> null
            1 -> "1 $unit"
            else -> "$n ${unit}s"
        }
    }
}
