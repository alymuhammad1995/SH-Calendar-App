package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A date in the Umm al-Qura Hijri calendar. Month is 1-based (1 = Muharram). */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    override fun toString(): String = "$year-$month-$day"
}

/**
 * Hijri conversion on the Umm al-Qura tables that ship with the platform (HijrahChronology),
 * so month lengths and leap years come from the official table rather than an arithmetic rule.
 */
object HijriConverter {

    private val chronology = HijrahChronology.INSTANCE

    fun fromGregorian(date: LocalDate, adjustmentDays: Int = 0): HijriDate {
        val h = HijrahDate.from(if (adjustmentDays == 0) date else date.plusDays(adjustmentDays.toLong()))
        return HijriDate(
            h.get(ChronoField.YEAR),
            h.get(ChronoField.MONTH_OF_YEAR),
            h.get(ChronoField.DAY_OF_MONTH)
        )
    }

    fun toGregorian(hijri: HijriDate, adjustmentDays: Int = 0): LocalDate {
        val date = LocalDate.from(HijrahDate.of(hijri.year, hijri.month, hijri.day))
        return if (adjustmentDays == 0) date else date.minusDays(adjustmentDays.toLong())
    }

    fun monthLength(year: Int, month: Int): Int =
        HijrahDate.of(year, month, 1).lengthOfMonth()

    fun yearLength(year: Int): Int = chronology.isLeapYear(year.toLong()).let {
        (1..12).sumOf { m -> monthLength(year, m) }
    }

    fun isLeapYear(year: Int): Boolean = yearLength(year) == 355

    fun isValid(year: Int, month: Int, day: Int): Boolean {
        if (month !in 1..12) return false
        val length = runCatching { monthLength(year, month) }.getOrNull() ?: return false
        return day in 1..length
    }

    fun monthRange(year: Int, month: Int): LocalDateRange {
        val first = toGregorian(HijriDate(year, month, 1))
        return LocalDateRange(first, first.plusDays(monthLength(year, month) - 1L))
    }
}

/**
 * Stepping months when the Hijri calendar is the primary one. The arrows have to walk Hijri months,
 * so the year rolls at Muharram and Dhu al-Hijjah rather than in January and December.
 */
object HijriMonthStepper {

    fun step(month: HijriDate, direction: Int): HijriDate = addMonths(month, direction)

    /** A date moved by whole Hijri months, keeping its day where the month is long enough. */
    fun addMonths(date: HijriDate, months: Int): HijriDate {
        var year = date.year
        var value = date.month + months
        while (value < 1) { value += 12; year -= 1 }
        while (value > 12) { value -= 12; year += 1 }
        val day = date.day.coerceAtMost(HijriConverter.monthLength(year, value))
        return HijriDate(year, value, day)
    }
}

data class LocalDateRange(val start: LocalDate, val endInclusive: LocalDate) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)
}
