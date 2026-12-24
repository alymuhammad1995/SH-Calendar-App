package com.shoughi.calendar.google

import com.shoughi.calendar.data.EventEntity
import com.shoughi.calendar.domain.GoogleEvent
import com.shoughi.calendar.domain.SyncAction
import com.shoughi.calendar.domain.SyncMerge
import com.shoughi.calendar.domain.SyncSide
import java.time.ZoneId

/** What one sync did, so the screen can say something true instead of "done". */
data class SyncReport(
    val pushed: Int = 0,
    val pulled: Int = 0,
    val deletedHere: Int = 0,
    val deletedThere: Int = 0,
    val fullResync: Boolean = false
) {
    val changed: Int get() = pushed + pulled + deletedHere + deletedThere

    operator fun plus(other: SyncReport) = SyncReport(
        pushed = pushed + other.pushed,
        pulled = pulled + other.pulled,
        deletedHere = deletedHere + other.deletedHere,
        deletedThere = deletedThere + other.deletedThere,
        fullResync = fullResync || other.fullResync
    )
}

/** The local half of a sync, as an interface so the engine can be tested against a fake. */
interface SyncStore {
    suspend fun events(calendarId: Long): List<EventEntity>
    suspend fun upsert(event: EventEntity): Long
    suspend fun delete(id: Long)
    suspend fun setRemoteId(id: Long, remoteId: String)
}

/**
 * One sync of one calendar, in both directions.
 *
 * The decisions are all [SyncMerge]'s; this class only carries them out: read what changed on
 * Google since the last sync, match each event to its local row by Google's id, decide, and apply.
 * A local row without a remote id is a new event and goes up once; from then on the two are the
 * same event and cannot duplicate.
 *
 * A deletion made here travels up: the row stays as a tombstone until Google has been told, and
 * only then is it removed. Without that, a deleted row and a row that was never synced look the
 * same, and the event would come back on the next pass.
 */
class SyncEngine(
    private val service: GoogleCalendarService,
    private val store: SyncStore,
    private val zone: ZoneId = ZoneId.systemDefault()
) {

    suspend fun sync(
        token: String,
        googleCalendarId: String,
        localCalendarId: Long,
        lastSyncAt: Long,
        syncToken: String? = null
    ): Pair<SyncReport, String?> {
        val first = service.events(token, googleCalendarId, syncToken)
        // Google expires a cursor, and answers 410 when it does. Reading nothing and calling that a
        // sync would leave the two sides quietly apart until something else changed, so the expired
        // cursor is dropped and the whole calendar is read again in the same pass.
        val page = if (first.fullResyncRequired) {
            service.events(token, googleCalendarId, null)
        } else {
            first
        }
        val local = store.events(localCalendarId)
        val localByRemote = local.mapNotNull { row -> row.remoteId?.let { it to row } }.toMap()
        var pushed = 0
        var pulled = 0
        var deletedHere = 0
        var deletedThere = 0

        for (event in page.events) {
            val row = localByRemote[event.id]
            if (row == null) {
                if (!event.cancelled) {
                    store.upsert(entityOf(event, localCalendarId))
                    pulled++
                }
                continue
            }
            val action = SyncMerge.decide(
                local = SyncSide(
                    exists = true,
                    modifiedAt = row.deletedAt ?: row.modifiedAt,
                    deleted = row.deletedAt != null
                ),
                remote = SyncSide(exists = true, modifiedAt = event.updatedAt, deleted = event.cancelled),
                lastSyncAt = lastSyncAt
            )
            when (action) {
                SyncAction.PULL -> {
                    if (event.cancelled) {
                        store.delete(row.id)
                        deletedHere++
                    } else {
                        store.upsert(entityOf(event, localCalendarId).copy(id = row.id))
                        pulled++
                    }
                }
                SyncAction.PUSH -> {
                    val sent = service.updateEvent(token, googleCalendarId, eventOf(row, event.id))
                    store.upsert(row.copy(modifiedAt = sent.updatedAt.takeIf { it > 0 } ?: row.modifiedAt))
                    pushed++
                }
                SyncAction.DELETE_LOCAL -> {
                    store.delete(row.id)
                    deletedHere++
                }
                SyncAction.DELETE_REMOTE -> {
                    // Deleted here, untouched on Google: tell Google, and only then let the row go.
                    service.deleteEvent(token, googleCalendarId, event.id)
                    store.delete(row.id)
                    deletedThere++
                }
                else -> Unit
            }
        }

        for (row in local.filter { it.remoteId == null }) {
            val sent = service.insertEvent(token, googleCalendarId, eventOf(row, ""))
            store.setRemoteId(row.id, sent.id)
            if (sent.updatedAt > 0) store.upsert(row.copy(remoteId = sent.id, modifiedAt = sent.updatedAt))
            pushed++
        }

        return SyncReport(
            pushed = pushed,
            pulled = pulled,
            deletedHere = deletedHere,
            deletedThere = deletedThere,
            fullResync = first.fullResyncRequired
        ) to page.nextSyncToken
    }

    private fun entityOf(event: GoogleEvent, calendarId: Long): EventEntity {
        val pulled = com.shoughi.calendar.domain.Rrule.parse(event.recurrence)
        return EventEntity(
        title = event.title,
        startAt = event.start.atZone(zone).toInstant().toEpochMilli(),
        durationMinutes = event.durationMinutes,
        allDay = event.allDay,
        calendarId = calendarId,
        note = event.note,
        location = event.location,
        recurrence = pulled.recurrence,
        recurrenceInterval = pulled.interval,
        recurrenceCount = pulled.count,
        recurrenceWeekday = pulled.weekday?.value,
        recurrenceWeekOfMonth = pulled.weekOfMonth,
        remoteId = event.id,
        modifiedAt = event.updatedAt
        )
    }

    private fun eventOf(row: EventEntity, remoteId: String) = GoogleEvent(
        id = remoteId,
        title = row.title,
        start = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(row.startAt), zone),
        durationMinutes = row.durationMinutes,
        allDay = row.allDay,
        note = row.note,
        location = row.location,
        recurrence = com.shoughi.calendar.domain.Rrule.build(
            recurrence = com.shoughi.calendar.domain.Recurrence.fromStorage(row.recurrence),
            interval = row.recurrenceInterval,
            count = row.recurrenceCount,
            weekday = row.recurrenceWeekday?.let { java.time.DayOfWeek.of(it) },
            weekOfMonth = row.recurrenceWeekOfMonth,
            until = row.until?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
        )?.let { "RRULE:" + it }
    )

    /** Our repeats are stored as a name; Google carries the whole rule line. */
    private fun recurrenceName(rule: String?): String {
        val line = rule?.uppercase() ?: return "NONE"
        val at = line.indexOf("FREQ=")
        if (at < 0) return "NONE"
        val frequency = line.substring(at + 5).substringBefore(';').trim()
        return if (frequency in setOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY")) frequency else "NONE"
    }
}
