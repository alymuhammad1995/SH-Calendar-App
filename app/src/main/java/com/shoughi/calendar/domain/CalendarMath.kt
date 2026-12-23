package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object CalendarMath {

    fun leadingBlanks(month: YearMonth, firstDayOfWeek: DayOfWeek): Int {
        val firstDow = month.atDay(1).dayOfWeek.value
        return Math.floorMod(firstDow - firstDayOfWeek.value, 7)
    }

    fun weekCount(month: YearMonth, firstDayOfWeek: DayOfWeek): Int =
        (leadingBlanks(month, firstDayOfWeek) + month.lengthOfMonth() + 6) / 7

    /** Every cell of the month grid, including the neighbouring days that fill the first and last week. */
    fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
        val start = month.atDay(1).minusDays(leadingBlanks(month, firstDayOfWeek).toLong())
        return (0 until weekCount(month, firstDayOfWeek) * 7).map { start.plusDays(it.toLong()) }
    }

    fun weekdayOrder(firstDayOfWeek: DayOfWeek): List<DayOfWeek> =
        (0..6).map { firstDayOfWeek.plus(it.toLong()) }

    /**
     * The grid of a Hijri month, as Gregorian dates.
     *
     * A Hijri month is 29 or 30 days and starts on whichever weekday the moon says, so the grid is
     * built from the first day of that Hijri month rather than from a Gregorian month: the same
     * seven columns, the leading blanks before day one, and whole weeks so the last row is complete.
     * Six rows, so the page does not jump between a five row month and a six row one.
     */
    fun hijriMonthGrid(
        hijriYear: Int,
        hijriMonth: Int,
        firstDayOfWeek: DayOfWeek,
        adjustmentDays: Int = 0,
        rows: Int? = null
    ): List<LocalDate> {
        val first = HijriConverter.toGregorian(HijriDate(hijriYear, hijriMonth, 1), adjustmentDays)
        val leading = Math.floorMod(first.dayOfWeek.value - firstDayOfWeek.value, 7)
        val length = HijriConverter.monthLength(hijriYear, hijriMonth)
        // Only the rows the month needs: a 29 day month that starts mid-week fits in five, and a
        // sixth row of next month's days reads as a mistake rather than as a calendar.
        val weeks = rows ?: ((leading + length + 6) / 7)
        val start = first.minusDays(leading.toLong())
        return (0 until weeks * 7).map { start.plusDays(it.toLong()) }
    }

    /** How many days the Hijri month has, 29 or 30, from the same tables the converter uses. */
    fun hijriMonthLength(hijriYear: Int, hijriMonth: Int): Int =
        HijriConverter.monthLength(hijriYear, hijriMonth)
}
