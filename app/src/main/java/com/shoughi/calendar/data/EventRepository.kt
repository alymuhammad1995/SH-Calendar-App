package com.shoughi.calendar.data

import com.shoughi.calendar.domain.QuickEvent
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import com.shoughi.calendar.domain.RecurrenceSpec
import com.shoughi.calendar.domain.Reminders
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class CalendarEvent(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int = 60,
    /** True when the event takes whole days rather than hours. */
    val allDay: Boolean = false,
    val note: String? = null,
    val location: String? = null,
    /** A link he attached to the event. */
    val url: String? = null,
    val reminders: List<Int> = Reminders.DEFAULT,
    val calendarId: Long = 1,
    /** The colour he picked for this event alone, or null to wear its calendar's colour. */
    val colorArgb: Long? = null,
    val recurrence: Recurrence = Recurrence.NONE,
    /** Whether a monthly or yearly repeat counts Gregorian or Hijri months and years. */
    val recurrenceBasis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
    val exceptions: Set<LocalDate> = emptySet(),
    val until: LocalDate? = null,
    /** Every N days, weeks, months or years. */
    val recurrenceInterval: Int = 1,
    /** How many occurrences the series may have, or null for no count. */
    val recurrenceCount: Int? = null,
    /** MONTHLY_WEEKDAY: which weekday, and which of its turns in the month. */
    val recurrenceWeekday: java.time.DayOfWeek? = null,
    val recurrenceWeekOfMonth: Int? = null,
    /** The zone the wall time belongs to, or null when the event travels with the phone. */
    val zone: ZoneId? = null,
    /** Minutes of travel to reach the place, or zero when he has not said. */
    val travelMinutes: Int = 0,
    /** The people he invited and what each one answered. */
    val attendees: List<com.shoughi.calendar.domain.Attendees.Person> = emptyList()
) {
    /** The series rules as one value, for whoever expands them. */
    val repeatSpec: RecurrenceSpec
        get() = RecurrenceSpec(
            recurrence = recurrence,
            basis = recurrenceBasis,
            interval = recurrenceInterval,
            count = recurrenceCount,
            weekday = recurrenceWeekday,
            weekOfMonth = recurrenceWeekOfMonth,
            until = until,
            exceptions = exceptions
        )
}

class EventRepository(private val dao: EventDao, private val zone: ZoneId = ZoneId.systemDefault()) {

    fun observeAll(): Flow<List<CalendarEvent>> = dao.observeAll().map { list -> list.map { it.toDomain(zone) } }

    suspend fun add(
        event: QuickEvent,
        recurrence: Recurrence = Recurrence.NONE,
        reminders: List<Int> = listOf(event.reminderMinutesBefore),
        calendarId: Long = 1,
        recurrenceBasis: RecurrenceBasis = RecurrenceBasis.GREGORIAN,
        colorArgb: Long? = null,
        recurrenceInterval: Int = 1,
        recurrenceCount: Int? = null,
        recurrenceWeekday: java.time.DayOfWeek? = null,
        recurrenceWeekOfMonth: Int? = null,
        zone: ZoneId? = null
    ): Long = dao.insert(
        EventEntity(
            title = event.title,
            startAt = event.start.atZone(zone ?: this.zone).toInstant().toEpochMilli(),
            durationMinutes = event.durationMinutes,
            allDay = event.allDay,
            note = event.note,
            colorArgb = colorArgb,
            zoneId = zone?.id,
            location = event.location,
            url = event.url,
            // The first offset keeps the original column, the rest ride along beside it.
            reminderMinutesBefore = reminders.firstOrNull(),
            extraReminders = Reminders.encode(reminders.drop(1)),
            calendarId = calendarId,
            recurrence = recurrence.name,
            recurrenceBasis = recurrenceBasis.key,
            recurrenceInterval = recurrenceInterval,
            recurrenceCount = recurrenceCount,
            recurrenceWeekday = recurrenceWeekday?.value,
            recurrenceWeekOfMonth = recurrenceWeekOfMonth
        )
    )

    /**
     * The editor saving an event that already exists.
     *
     * Only the fields the editor owns are written. The series rules the editor does not touch - the
     * dates he skipped and the end of the series - stay as they were, so editing a title cannot
     * quietly bring back an occurrence he removed.
     */
    suspend fun update(
        id: Long,
        title: String,
        start: LocalDateTime,
        durationMinutes: Int,
        allDay: Boolean,
        calendarId: Long,
        recurrence: Recurrence,
        recurrenceBasis: RecurrenceBasis,
        reminders: List<Int>,
        location: String?,
        note: String?,
        url: String?,
        recurrenceInterval: Int = 1,
        recurrenceCount: Int? = null,
        recurrenceWeekday: java.time.DayOfWeek? = null,
        recurrenceWeekOfMonth: Int? = null,
        until: LocalDate? = null,
        zone: ZoneId? = null
    ) {
        val current = dao.byId(id) ?: return
        dao.update(
            current.copy(
                title = title,
                startAt = start.atZone(zone ?: this.zone).toInstant().toEpochMilli(),
                zoneId = zone?.id,
                durationMinutes = durationMinutes,
                allDay = allDay,
                calendarId = calendarId,
                recurrence = recurrence.name,
                recurrenceBasis = recurrenceBasis.key,
                recurrenceInterval = recurrenceInterval,
                recurrenceCount = recurrenceCount,
                recurrenceWeekday = recurrenceWeekday?.value,
                recurrenceWeekOfMonth = recurrenceWeekOfMonth,
                until = until?.toString(),
                reminderMinutesBefore = reminders.firstOrNull(),
                extraReminders = Reminders.encode(reminders.drop(1)),
                location = location,
                note = note,
                url = url,
                modifiedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * "This and all following": ends the series the day before [date] and starts a new series
     * from [date] with the same title and rule. Everything before the split is untouched.
     */
    suspend fun splitSeries(id: Long, date: LocalDate) {
        val entity = dao.byId(id) ?: return
        val start = java.time.LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(entity.startAt), zone
        )
        val offset = java.time.temporal.ChronoUnit.DAYS.between(start.toLocalDate(), date)
        if (offset <= 0) return
        val newStart = start.plusDays(offset)
        dao.setUntil(id, date.minusDays(1).toString())
        dao.insert(
            entity.copy(
                id = 0,
                startAt = newStart.atZone(zone).toInstant().toEpochMilli(),
                exceptions = "",
                until = entity.until
            )
        )
    }

    /** Ends a series on a date. A new event has no row to copy, so its end is written here. */
    suspend fun setUntil(id: Long, until: LocalDate) = dao.setUntil(id, until.toString())

    /** A drag or a resize: the event keeps its identity, its title and its reminders. */
    suspend fun moveTo(id: Long, start: LocalDateTime, durationMinutes: Int) =
        dao.updateTiming(id, start.atZone(zone).toInstant().toEpochMilli(), durationMinutes)

    /** Removes one occurrence from a series without touching the rest. */
    suspend fun skipOccurrence(id: Long, date: LocalDate) {
        val entity = dao.byId(id) ?: return
        val existing = entity.exceptions.split(',').filter { it.isNotBlank() }.toMutableSet()
        existing.add(date.toString())
        dao.updateExceptions(id, existing.joinToString(","))
    }

    suspend fun upcoming(from: Instant): List<CalendarEvent> =
        dao.from(from.toEpochMilli()).map { it.toDomain(zone) }

    suspend fun byId(id: Long): CalendarEvent? = dao.byId(id)?.toDomain(zone)

    /**
     * Deleting an event deletes it here at once, and leaves a tombstone behind when Google has a
     * copy, so the sync can carry the deletion up. An event that never went to Google is removed
     * outright: there is nothing to tell.
     */
    /**
     * A copy of an event: same everything, new identity. The copy has never been on Google, so it
     * carries no remote id and no tombstone, and its skipped occurrences are not carried over - a
     * copy of a series is a whole series.
     */
    suspend fun duplicate(id: Long): Long? {
        val row = dao.byId(id) ?: return null
        val now = System.currentTimeMillis()
        return dao.insert(
            row.copy(
                id = 0,
                remoteId = null,
                deletedAt = null,
                exceptions = "",
                createdAt = now,
                modifiedAt = now
            )
        )
    }

    /** The row as it stands, tombstone included, so a delete can be undone a moment later. */
    suspend fun snapshot(id: Long): EventEntity? = dao.byIdIncludingDeleted(id)

    /**
     * Puts a deleted event back exactly as it was: its own id, its own reminders, its own place in
     * the series. A row that was only marked deleted is brought back rather than inserted again, so
     * the copy on Google is not duplicated.
     */
    suspend fun restore(entity: EventEntity) {
        if (dao.byIdIncludingDeleted(entity.id) != null) {
            dao.restoreTombstone(entity.id)
        } else {
            dao.insert(entity.copy(deletedAt = null))
        }
    }

    suspend fun delete(id: Long) {
        val row = dao.byIdIncludingDeleted(id) ?: return
        if (row.remoteId == null) dao.delete(id) else dao.markDeleted(id, System.currentTimeMillis())
    }

    fun domainOf(entity: EventEntity): CalendarEvent = entity.toDomain(zone)

    fun entityOf(event: CalendarEvent): EventEntity = EventEntity(
        id = event.id,
        title = event.title,
        startAt = event.start.atZone(zone).toInstant().toEpochMilli(),
        durationMinutes = event.durationMinutes,
        allDay = event.allDay,
        note = event.note,
        location = event.location,
        url = event.url,
        reminderMinutesBefore = event.reminders.firstOrNull(),
        extraReminders = Reminders.encode(event.reminders.drop(1)),
        calendarId = event.calendarId,
        recurrence = event.recurrence.name,
        recurrenceBasis = event.recurrenceBasis.key,
        exceptions = event.exceptions.joinToString(",") { it.toString() },
        until = event.until?.toString(),
        recurrenceInterval = event.recurrenceInterval,
        recurrenceCount = event.recurrenceCount,
        recurrenceWeekday = event.recurrenceWeekday?.value,
        recurrenceWeekOfMonth = event.recurrenceWeekOfMonth,
        zoneId = event.zone?.id,
        colorArgb = event.colorArgb,
        travelMinutes = event.travelMinutes,
        attendees = com.shoughi.calendar.domain.Attendees.encode(event.attendees)
    )

    private fun EventEntity.toDomain(zone: ZoneId) = CalendarEvent(
        colorArgb = colorArgb,
        id = id,
        title = title,
        start = LocalDateTime.ofInstant(Instant.ofEpochMilli(startAt), zone),
        durationMinutes = durationMinutes,
        allDay = allDay,
        note = note,
        location = location,
        url = url,
        reminders = listOfNotNull(reminderMinutesBefore) + Reminders.parse(extraReminders),
        calendarId = calendarId,
        recurrence = Recurrence.fromStorage(recurrence),
        recurrenceBasis = RecurrenceBasis.from(recurrenceBasis),
        exceptions = exceptions.split(',').filter { it.isNotBlank() }.mapNotNull {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }.toSet(),
        until = until?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        recurrenceInterval = recurrenceInterval,
        recurrenceCount = recurrenceCount,
        recurrenceWeekday = recurrenceWeekday?.let { java.time.DayOfWeek.of(it) },
        recurrenceWeekOfMonth = recurrenceWeekOfMonth,
        zone = zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() },
        travelMinutes = travelMinutes,
        attendees = com.shoughi.calendar.domain.Attendees.parse(attendees)
    )
}
