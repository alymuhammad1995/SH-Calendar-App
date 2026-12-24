package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent

/** A calendar as the screens see it: an id, a name, a colour and whether it is showing. */
data class CalendarInfo(
    val id: Long,
    val name: String,
    val colorArgb: Long,
    val visible: Boolean,
    /** Minutes before an event in this calendar reminds by default, or null for no reminder. */
    val defaultReminderMinutes: Int? = 10,
    /** The ringtone this calendar's reminders make, SILENT, or null for the phone's own sound. */
    val soundUri: String? = null
)

/**
 * Which events are on screen. Hiding a calendar hides its events everywhere without touching the
 * database, and an event whose calendar no longer exists is treated as hidden rather than shown in
 * a colour nobody can explain.
 */
object CalendarFilter {

    fun visibleEvents(events: List<CalendarEvent>, calendars: List<CalendarInfo>): List<CalendarEvent> {
        val visible = calendars.filter { it.visible }.map { it.id }.toSet()
        return events.filter { it.calendarId in visible }
    }

    /** The colour an event is drawn in: its own if he gave it one, otherwise its calendar's. */
    fun colorOf(event: CalendarEvent, calendars: List<CalendarInfo>): Long =
        event.colorArgb ?: colorOf(event.calendarId, calendars)

    fun colorOf(calendarId: Long, calendars: List<CalendarInfo>): Long =
        calendars.firstOrNull { it.id == calendarId }?.colorArgb ?: CalendarPalette.DEFAULT_COLOR_ARGB
}
