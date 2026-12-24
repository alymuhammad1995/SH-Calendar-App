package com.shoughi.calendar.data

import com.shoughi.calendar.domain.IcsEvent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The bridge between the app's rows and the .ics file.
 *
 * A row keeps its start as an instant, an .ics file keeps a wall clock, so the phone's own zone is
 * the one that decides which hour a written event names and which instant a read one lands on. The
 * repeat, its end and its exceptions are stored exactly as the format spells them.
 */
object IcsMapping {

    fun toIcs(event: EventEntity, zone: ZoneId = ZoneId.systemDefault()): IcsEvent = IcsEvent(
        uid = "sh-event-" + event.id + "@sh-calendar",
        title = event.title,
        start = LocalDateTime.ofInstant(Instant.ofEpochMilli(event.startAt), zone),
        durationMinutes = event.durationMinutes,
        allDay = event.allDay,
        note = event.note,
        location = event.location,
        recurrence = event.recurrence,
        interval = event.recurrenceInterval,
        count = event.recurrenceCount,
        weekday = event.recurrenceWeekday?.let { java.time.DayOfWeek.of(it) },
        weekOfMonth = event.recurrenceWeekOfMonth,
        until = event.until?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        exceptions = event.exceptions.split(',')
            .mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
    )

    /** A row for an imported event, in the calendar it is being imported into. */
    fun toEntity(
        event: IcsEvent,
        calendarId: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): EventEntity = EventEntity(
        title = event.title,
        startAt = event.start.atZone(zone).toInstant().toEpochMilli(),
        durationMinutes = event.durationMinutes,
        allDay = event.allDay,
        calendarId = calendarId,
        note = event.note,
        location = event.location,
        recurrence = event.recurrence,
        recurrenceInterval = event.interval,
        recurrenceCount = event.count,
        recurrenceWeekday = event.weekday?.value,
        recurrenceWeekOfMonth = event.weekOfMonth,
        until = event.until?.toString(),
        exceptions = event.exceptions.joinToString(",") { it.toString() }
    )
}
