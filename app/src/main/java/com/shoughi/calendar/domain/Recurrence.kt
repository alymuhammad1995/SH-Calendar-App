package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

enum class Recurrence {
    NONE, DAILY, WEEKLY, MONTHLY, YEARLY;

    companion object {
        fun fromStorage(value: String?): Recurrence =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

/**
 * Which calendar a repeating event counts its months and years in. A day is a day and a week is a
 * week in both, but a month is not: a Gregorian monthly series drifts about eleven days a year
 * against the Hijri month, and "every Ramadan" can only be said in Hijri.
 */
enum class RecurrenceBasis(val key: String, val arabic: String) {
    GREGORIAN("gregorian", "ميلادي"),
    HIJRI("hijri", "هجري");

    companion object {
        fun from(key: String?): RecurrenceBasis = entries.firstOrNull { it.key == key } ?: GREGORIAN
    }
}

/** Expands a repeating event into the dates it occurs on, skipping the exceptions. */
object RecurrenceExpander {

    fun occurrences(
        start: LocalDateTime,
        recurrence: Recurrence,
        exceptions: Set<LocalDate>,
        from: LocalDate,
        to: LocalDate,
        until: LocalDate? = null,
        basis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
        hijriAdjustment: Int = 0
    ): List<LocalDateTime> {
        if (recurrence == Recurrence.NONE) {
            return if (!start.toLocalDate().isBefore(from) && !start.toLocalDate().isAfter(to) &&
                start.toLocalDate() !in exceptions
            ) listOf(start) else emptyList()
        }
        val result = mutableListOf<LocalDateTime>()
        var index = 0
        while (true) {
            val date = dateFor(start.toLocalDate(), recurrence, index, basis, hijriAdjustment)
            if (date.isAfter(to)) break
            if (until != null && date.isAfter(until)) break
            if (!date.isBefore(from) && date !in exceptions) {
                result.add(LocalDateTime.of(date, start.toLocalTime()))
            }
            index++
            if (index > 5000) break
        }
        return result
    }

    /** Month arithmetic clamps to the last day, so 31 January repeats on 28 or 29 February. */
    fun dateFor(
        first: LocalDate,
        recurrence: Recurrence,
        index: Int,
        basis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
        hijriAdjustment: Int = 0
    ): LocalDate = when (recurrence) {
        Recurrence.NONE -> first
        Recurrence.DAILY -> first.plusDays(index.toLong())
        // A week is seven days in either calendar, so only months and years consult the basis.
        Recurrence.WEEKLY -> first.plusWeeks(index.toLong())
        Recurrence.MONTHLY -> addMonths(first, index, basis, hijriAdjustment)
        Recurrence.YEARLY -> addMonths(first, index * 12, basis, hijriAdjustment)
    }

    /**
     * A month later in whichever calendar the series counts in. With a Hijri basis the day is kept
     * where the target month is long enough and clamped where it is not, so a series on 30 Ramadan
     * lands on 29 Shawwal rather than skipping the month entirely.
     */
    private fun addMonths(
        first: LocalDate,
        months: Int,
        basis: RecurrenceBasis,
        hijriAdjustment: Int
    ): LocalDate {
        if (basis == RecurrenceBasis.HIJRI) {
            val start = HijriConverter.fromGregorian(first, hijriAdjustment)
            val moved = HijriMonthStepper.addMonths(start, months)
            return HijriConverter.toGregorian(moved, hijriAdjustment)
        }
        val target = YearMonth.from(first).plusMonths(months.toLong())
        val day = minOf(first.dayOfMonth, target.lengthOfMonth())
        return target.atDay(day)
    }

}
