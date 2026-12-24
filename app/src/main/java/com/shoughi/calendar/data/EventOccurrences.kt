package com.shoughi.calendar.data

import com.shoughi.calendar.domain.RecurrenceExpander
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The dates an event actually happens, written as the clock here reads them.
 *
 * An event with a zone of its own keeps that zone's wall time: nine in the morning in Cairo is nine
 * in the morning in Cairo whether he is in Cairo or in Tokyo, and only then is it turned into what
 * the clock in his hand says. An event without a zone travels with the phone, which is the ordinary
 * case and needs no conversion at all.
 */
fun CalendarEvent.occurrences(
    from: LocalDate,
    to: LocalDate,
    deviceZone: ZoneId,
    hijriAdjustment: Int
): List<LocalDateTime> {
    val eventZone = zone
    if (eventZone == null || eventZone == deviceZone) {
        return RecurrenceExpander.occurrences(start, repeatSpec, from, to, hijriAdjustment)
    }
    // The wall time the event was written in, in its own zone.
    val wall = start.atZone(deviceZone).withZoneSameInstant(eventZone).toLocalDateTime()
    // A day either side: the same wall time can land on the neighbouring date here, and a window
    // drawn one day short would drop an occurrence at the edge of the month.
    return RecurrenceExpander
        .occurrences(wall, repeatSpec, from.minusDays(1), to.plusDays(1), hijriAdjustment)
        .map { it.atZone(eventZone).withZoneSameInstant(deviceZone).toLocalDateTime() }
        .filter { !it.toLocalDate().isBefore(from) && !it.toLocalDate().isAfter(to) }
        .sorted()
}
