package com.shoughi.calendar.google

import java.time.ZoneId

/**
 * Where one calendar's last sync left off: the moment it finished, and Google's cursor.
 *
 * Kept per Google calendar id, because the cursor is Google's and belongs to that calendar alone.
 */
interface SyncMarks {
    fun lastSyncAt(googleCalendarId: String): Long
    fun syncToken(googleCalendarId: String): String?
    fun record(googleCalendarId: String, at: Long, token: String?)
}

/** What a pass over every linked calendar did, and when it finished. */
data class SyncOutcome(val report: SyncReport, val at: Long)

/**
 * One pass over every calendar that is linked to Google.
 *
 * A calendar's cursor is recorded only after its own sync returned, so a failure halfway leaves that
 * calendar reading from the same place next time instead of skipping what the failed pass never
 * applied.
 */
class SyncRunner(
    private val service: GoogleCalendarService,
    private val store: SyncStore,
    private val marks: SyncMarks,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val now: () -> Long = { System.currentTimeMillis() }
) {

    data class Link(val localCalendarId: Long, val googleCalendarId: String)

    suspend fun run(token: String, links: List<Link>): SyncOutcome {
        val engine = SyncEngine(service, store, zone)
        var total = SyncReport()
        for (link in links) {
            val (report, nextToken) = engine.sync(
                token = token,
                googleCalendarId = link.googleCalendarId,
                localCalendarId = link.localCalendarId,
                lastSyncAt = marks.lastSyncAt(link.googleCalendarId),
                syncToken = marks.syncToken(link.googleCalendarId)
            )
            marks.record(link.googleCalendarId, now(), nextToken)
            total += report
        }
        return SyncOutcome(total, now())
    }
}
