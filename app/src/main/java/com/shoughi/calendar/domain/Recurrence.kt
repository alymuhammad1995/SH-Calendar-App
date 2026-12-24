package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class Recurrence {
    NONE, DAILY, WEEKLY, MONTHLY, MONTHLY_WEEKDAY, YEARLY;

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

/**
 * The rules of a series, gathered in one place so every caller expands an event the same way.
 *
 * A plain repeat is one of the five kinds with an interval: every two weeks, every three days,
 * every other month. [weekday] and [weekOfMonth] only mean something for [Recurrence.MONTHLY_WEEKDAY],
 * which is how "the last Thursday of every month" is said. A series can end by a date ([until]), by
 * a number of occurrences ([count]), or not at all.
 */
data class RecurrenceSpec(
    val recurrence: Recurrence = Recurrence.NONE,
    val basis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
    /** Every N days, weeks, months or years. One is the ordinary case. */
    val interval: Int = 1,
    /** How many occurrences the series may have, counted from the first, or null for no count. */
    val count: Int? = null,
    /** MONTHLY_WEEKDAY only: which weekday, such as Thursday. */
    val weekday: DayOfWeek? = null,
    /** MONTHLY_WEEKDAY only: 1 to 4 for the first to fourth, -1 for the last of the month. */
    val weekOfMonth: Int? = null,
    /** The last date the series may occur on, or null. */
    val until: LocalDate? = null,
    /** Dates taken out of the series one by one. */
    val exceptions: Set<LocalDate> = emptySet()
) {
    companion object {
        val NONE = RecurrenceSpec()
    }
}

/** Expands a repeating event into the dates it occurs on, skipping the exceptions. */
object RecurrenceExpander {

    fun occurrences(
        start: LocalDateTime,
        spec: RecurrenceSpec,
        from: LocalDate,
        to: LocalDate,
        hijriAdjustment: Int = 0
    ): List<LocalDateTime> = occurrences(
        start = start,
        recurrence = spec.recurrence,
        exceptions = spec.exceptions,
        from = from,
        to = to,
        until = spec.until,
        basis = spec.basis,
        hijriAdjustment = hijriAdjustment,
        interval = spec.interval,
        count = spec.count,
        weekday = spec.weekday,
        weekOfMonth = spec.weekOfMonth
    )

    fun occurrences(
        start: LocalDateTime,
        recurrence: Recurrence,
        exceptions: Set<LocalDate>,
        from: LocalDate,
        to: LocalDate,
        until: LocalDate? = null,
        basis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
        hijriAdjustment: Int = 0,
        interval: Int = 1,
        count: Int? = null,
        weekday: DayOfWeek? = null,
        weekOfMonth: Int? = null
    ): List<LocalDateTime> {
        if (recurrence == Recurrence.NONE) {
            return if (!start.toLocalDate().isBefore(from) && !start.toLocalDate().isAfter(to) &&
                start.toLocalDate() !in exceptions
            ) listOf(start) else emptyList()
        }
        val step = interval.coerceAtLeast(1)
        val result = mutableListOf<LocalDateTime>()
        var index = 0
        while (true) {
            // The count is the series' own length, so it is spent whether or not the occurrence
            // falls inside the window being drawn.
            if (count != null && index >= count) break
            val date = dateFor(
                start.toLocalDate(), recurrence, index, basis, hijriAdjustment, step, weekday, weekOfMonth
            )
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
        hijriAdjustment: Int = 0,
        interval: Int = 1,
        weekday: DayOfWeek? = null,
        weekOfMonth: Int? = null
    ): LocalDate {
        val step = interval.coerceAtLeast(1)
        return when (recurrence) {
            Recurrence.NONE -> first
            Recurrence.DAILY -> first.plusDays(index.toLong() * step)
            // A week is seven days in either calendar, so only months and years consult the basis.
            Recurrence.WEEKLY -> first.plusWeeks(index.toLong() * step)
            Recurrence.MONTHLY -> addMonths(first, index * step, basis, hijriAdjustment)
            // The weekday of the month counts Gregorian months: "the last Thursday" is a Gregorian
            // week, and the Hijri month it lands in is not the point of the rule.
            Recurrence.MONTHLY_WEEKDAY -> nthWeekday(
                first, index * step, weekday ?: first.dayOfWeek, weekOfMonth ?: -1
            )
            Recurrence.YEARLY -> addMonths(first, index * 12 * step, basis, hijriAdjustment)
        }
    }

    /**
     * The [week]th [weekday] of the month [months] after [first], or the last one when [week] is
     * negative. A fifth Thursday that the month does not have falls back to the last Thursday.
     */
    private fun nthWeekday(first: LocalDate, months: Int, weekday: DayOfWeek, week: Int): LocalDate {
        val month = YearMonth.from(first).plusMonths(months.toLong())
        val last = month.atEndOfMonth()
        if (week < 0) return last.with(TemporalAdjusters.previousOrSame(weekday))
        val target = month.atDay(1).with(TemporalAdjusters.nextOrSame(weekday))
            .plusWeeks((week - 1).toLong())
        return if (target.isAfter(last)) last.with(TemporalAdjusters.previousOrSame(weekday)) else target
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
