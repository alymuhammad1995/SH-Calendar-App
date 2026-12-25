package com.shoughi.calendar.domain

import java.time.LocalDate

/**
 * Birthdays, read from the phone's contacts and kept as whole-day events that come back every year.
 *
 * The contacts store a birthday three ways: a full date, a day and a month with no year, or a
 * timestamp. A birthday with no year still has to land on a date to be drawn, so it lands on 2000,
 * which is a leap year: the twenty-ninth of February keeps its day instead of being pushed to March.
 */
object Birthdays {

    /** The calendar row these live in, so they can be hidden like any other calendar. */
    const val CALENDAR_NAME = "أعياد الميلاد"

    /** The year given to a birthday whose year nobody wrote down. Leap, so 29 February survives. */
    const val UNKNOWN_YEAR = 2000

    fun parse(raw: String?): LocalDate? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        // "--05-02" and "05-02": the year is not known.
        val withoutDashes = value.removePrefix("--")
        val parts = withoutDashes.split('-')
        return runCatching {
            when (parts.size) {
                2 -> LocalDate.of(UNKNOWN_YEAR, parts[0].toInt(), parts[1].toInt())
                else -> {
                    val year = parts[0].toInt()
                    val month = parts[1].toInt()
                    val day = parts[2].take(2).toInt()
                    LocalDate.of(if (year <= 0) UNKNOWN_YEAR else year, month, day)
                }
            }
        }.getOrNull()
    }

    /** What the event is called: the person's name. The calendar row already says what these are. */
    fun title(name: String): String = name.trim()
}
