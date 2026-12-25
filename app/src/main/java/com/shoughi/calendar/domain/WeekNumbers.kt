package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.temporal.WeekFields

/**
 * The number a week carries in the margin.
 *
 * The app counts its weeks from the day he starts them on, which is Saturday by default, so a row is
 * not an ISO week. The number shown is the ISO week of the row's first day: it is the number every
 * other calendar and every paper diary in the world prints, so a number read off this app means the
 * same thing in a meeting. A Hijri week number would mean nothing outside the app.
 */
object WeekNumbers {

    /** The ISO-8601 week number of a date, 1 to 53. */
    fun iso(date: LocalDate): Int = date.get(WeekFields.ISO.weekOfWeekBasedYear())

    /** The number for a row of seven days, read from the day the row starts on. */
    fun forRow(days: List<LocalDate>): Int? = days.firstOrNull()?.let { iso(it) }
}
