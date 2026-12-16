package app.steptwelve.domain

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/** Which chip design a milestone earns. [YEARS] is shared by every anniversary from 2 years on. */
enum class Chip { DAY_ONE, WEEK_1, WEEK_2, WEEK_3, MONTH_1, MONTH_2, MONTH_3, MONTH_6, MONTH_9, YEAR_1, MONTH_18, YEARS }

/** Clean time from a sobriety date, counted in calendar days. The sobriety date itself is day 0. */
data class CleanTime(
    val totalDays: Long,
    val period: Period,
    /** Milestones reached so far, oldest first. */
    val earned: List<Milestone>,
    val next: Milestone,
    val daysToNext: Long,
) {
    /** [years] is set for [Chip.YEARS] milestones. */
    data class Milestone(val label: String, val chip: Chip, val date: LocalDate, val years: Int? = null)

    companion object {
        /** Null when [sobrietyDate] is after [today]. */
        fun of(sobrietyDate: LocalDate, today: LocalDate): CleanTime? {
            if (sobrietyDate.isAfter(today)) return null
            val all = milestones(sobrietyDate)
            val next = all.first { it.date.isAfter(today) }
            return CleanTime(
                totalDays = ChronoUnit.DAYS.between(sobrietyDate, today),
                period = Period.between(sobrietyDate, today),
                earned = all.takeWhile { !it.date.isAfter(today) }.toList(),
                next = next,
                daysToNext = ChronoUnit.DAYS.between(today, next.date),
            )
        }

        /** Every milestone in order: 24 hours, 1-3 weeks, 1/2/3/6/9 months, 1 year, 18 months, then every year. */
        fun milestones(start: LocalDate): Sequence<Milestone> {
            val early = sequenceOf(
                Milestone("24 hours", Chip.DAY_ONE, start.plusDays(1)),
                Milestone("1 week", Chip.WEEK_1, start.plusWeeks(1)),
                Milestone("2 weeks", Chip.WEEK_2, start.plusWeeks(2)),
                Milestone("3 weeks", Chip.WEEK_3, start.plusWeeks(3)),
                Milestone("1 month", Chip.MONTH_1, start.plusMonths(1)),
                Milestone("2 months", Chip.MONTH_2, start.plusMonths(2)),
                Milestone("3 months", Chip.MONTH_3, start.plusMonths(3)),
                Milestone("6 months", Chip.MONTH_6, start.plusMonths(6)),
                Milestone("9 months", Chip.MONTH_9, start.plusMonths(9)),
                Milestone("1 year", Chip.YEAR_1, start.plusYears(1)),
                Milestone("18 months", Chip.MONTH_18, start.plusMonths(18)),
            )
            val yearly = generateSequence(2) { it + 1 }.map { Milestone("$it years", Chip.YEARS, start.plusYears(it.toLong()), years = it) }
            return early + yearly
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
