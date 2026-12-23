package com.shoughi.calendar.domain

/** The reminders a calendar can be set to give by default, and the order they are walked in. */
object CalendarReminders {

    /** None, at the time, then the useful distances before it. */
    val OFFSETS: List<Int?> = listOf(null, 0, 5, 10, 15, 30, 60, 120, 1440)

    fun next(current: Int?): Int? {
        val at = OFFSETS.indexOf(current)
        return OFFSETS[(at + 1).mod(OFFSETS.size)]
    }
}
