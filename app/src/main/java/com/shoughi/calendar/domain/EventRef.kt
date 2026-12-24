package com.shoughi.calendar.domain

import java.time.LocalDateTime

/**
 * One occurrence of an event, ready to draw: the series id, the title, when it starts and how long
 * it runs. The week and day grids need the length to size a block, and the agenda needs it to print
 * a time range. Occurrences of a repeating event share the id but differ in start.
 */
data class EventRef(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int = DEFAULT_DURATION_MINUTES,
    /** True when the event takes whole days rather than hours: it has no time of day. */
    val allDay: Boolean = false,
    /** Where it happens, when the event says so. */
    val location: String? = null,
    val note: String? = null,
    val colorArgb: Long = CalendarPalette.DEFAULT_COLOR_ARGB,
    val calendarId: Long = 1,
    /** The event's own zone when it has one, so a time that is not the phone's can say so. */
    val zone: String? = null
) {
    val end: LocalDateTime get() = start.plusMinutes(durationMinutes.toLong())

    /** The last day the event covers, which is the same day for anything shorter than a whole day. */
    val lastDay: java.time.LocalDate
        get() = if (allDay && durationMinutes >= 1440) {
            start.toLocalDate().plusDays((durationMinutes / 1440).toLong() - 1)
        } else {
            start.toLocalDate()
        }

    fun covers(date: java.time.LocalDate): Boolean =
        !date.isBefore(start.toLocalDate()) && !date.isAfter(lastDay)

    companion object {
        const val DEFAULT_DURATION_MINUTES = 60
    }
}
