package com.shoughi.calendar.google

import com.shoughi.calendar.data.EventEntity
import com.shoughi.calendar.domain.GoogleEvent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** The engine against a fake Google: the right call in the right direction, for every case. */
class SyncEngineTest {

    private val zone = ZoneId.of("Africa/Cairo")
    private val synced = 1_000L

    private class FakeService(var page: GoogleCalendarService.EventPage) : GoogleCalendarService {
        val inserted = mutableListOf<GoogleEvent>()
        val updated = mutableListOf<GoogleEvent>()
        val deleted = mutableListOf<String>()
        var counter = 0
        override suspend fun events(token: String, calendarId: String, syncToken: String?) = page
        override suspend fun insertEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent {
            inserted += event
            counter++
            return event.copy(id = "g" + counter, updatedAt = 2_000)
        }
        override suspend fun updateEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent {
            updated += event
            return event.copy(updatedAt = 2_000)
        }
        override suspend fun deleteEvent(token: String, calendarId: String, remoteId: String) {
            deleted += remoteId
        }
    }

    private class FakeStore(var rows: MutableList<EventEntity>) : SyncStore {
        var nextId = 100L
        override suspend fun events(calendarId: Long) = rows.filter { it.calendarId == calendarId }
        override suspend fun upsert(event: EventEntity): Long {
            val id = if (event.id == 0L) nextId++ else event.id
            rows.removeAll { it.id == id }
            rows += event.copy(id = id)
            return id
        }
        override suspend fun delete(id: Long) { rows.removeAll { it.id == id } }
        override suspend fun setRemoteId(id: Long, remoteId: String) {
            rows = rows.map { if (it.id == id) it.copy(remoteId = remoteId) else it }.toMutableList()
        }
    }

    private fun remoteEvent(id: String, title: String, updatedAt: Long, cancelled: Boolean = false) = GoogleEvent(
        id = id,
        title = title,
        start = LocalDateTime.of(2026, 12, 24, 9, 0),
        durationMinutes = 60,
        allDay = false,
        updatedAt = updatedAt,
        cancelled = cancelled
    )

    private fun localRow(id: Long, remoteId: String?, title: String, modifiedAt: Long) = EventEntity(
        id = id,
        title = title,
        startAt = LocalDateTime.of(2026, 12, 24, 9, 0).atZone(zone).toInstant().toEpochMilli(),
        durationMinutes = 60,
        calendarId = 1,
        remoteId = remoteId,
        modifiedAt = modifiedAt
    )

    private fun run(service: FakeService, store: FakeStore) =
        runBlocking { SyncEngine(service, store, zone).sync("token", "primary", 1, synced) }

    @Test
    fun aNewEventOnGoogleComesDown() {
        val service = FakeService(GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "من جوجل", 1_500))))
        val store = FakeStore(mutableListOf())
        val (report, _) = run(service, store)
        assertEquals(1, report.pulled)
        assertEquals("من جوجل", store.rows.single().title)
        assertEquals("g1", store.rows.single().remoteId)
    }

    @Test
    fun aNewEventHereGoesUpOnceAndTakesItsId() {
        val service = FakeService(GoogleCalendarService.EventPage(emptyList()))
        val store = FakeStore(mutableListOf(localRow(7, null, "من هنا", synced)))
        val (report, _) = run(service, store)
        assertEquals(1, report.pushed)
        assertEquals(1, service.inserted.size)
        assertEquals("g1", store.rows.single().remoteId)
    }

    @Test
    fun aChangeHereGoesUp() {
        val service = FakeService(GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "قديم", 1_100))))
        val store = FakeStore(mutableListOf(localRow(7, "g1", "جديد", 1_900)))
        val (report, _) = run(service, store)
        assertEquals(1, report.pushed)
        assertEquals("جديد", service.updated.single().title)
    }

    @Test
    fun aChangeThereComesDown() {
        val service = FakeService(GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "من جوجل", 1_900))))
        val store = FakeStore(mutableListOf(localRow(7, "g1", "قديم", 1_100)))
        val (report, _) = run(service, store)
        assertEquals(1, report.pulled)
        assertEquals("من جوجل", store.rows.single().title)
        assertEquals(7L, store.rows.single().id)
    }

    @Test
    fun anEventDeletedOnGoogleIsDeletedHere() {
        val service = FakeService(
            GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "اتشال", 1_900, cancelled = true)))
        )
        // Untouched here since the last sync, so Google's delete is the only change there is.
        val store = FakeStore(mutableListOf(localRow(7, "g1", "قديم", synced)))
        val (report, _) = run(service, store)
        assertEquals(1, report.deletedHere)
        assertTrue(store.rows.isEmpty())
    }

    @Test
    fun aDeleteHereGoesUpAndTheRowGoesOnlyAfter() {
        // A tombstone: deleted here after the last sync, untouched on Google.
        val service = FakeService(
            GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "قديم", synced)))
        )
        val store = FakeStore(
            mutableListOf(localRow(7, "g1", "قديم", synced).copy(deletedAt = synced + 10))
        )
        val (report, _) = run(service, store)
        assertEquals(1, report.deletedThere)
        assertEquals(listOf("g1"), service.deleted)
        assertTrue("the row goes once Google has been told", store.rows.isEmpty())
    }

    @Test
    fun anEventEditedHereBeatsADeleteOnGoogle() {
        val service = FakeService(
            GoogleCalendarService.EventPage(listOf(remoteEvent("g1", "قديم", synced + 100, cancelled = true)))
        )
        val store = FakeStore(mutableListOf(localRow(7, "g1", "جديد", synced + 900)))
        val (report, _) = run(service, store)
        assertEquals(0, report.deletedHere)
        assertEquals(1, report.pushed)
    }

    @Test
    fun aRepeatingEventKeepsItsRuleComingDown() {
        val remote = remoteEvent("g1", "كل أسبوع", 1_500).copy(recurrence = "RRULE:FREQ=WEEKLY;UNTIL=20270301")
        val service = FakeService(GoogleCalendarService.EventPage(listOf(remote)))
        val store = FakeStore(mutableListOf())
        run(service, store)
        assertEquals("WEEKLY", store.rows.single().recurrence)
    }

    @Test
    fun aRepeatingEventKeepsItsRuleGoingUp() {
        val service = FakeService(GoogleCalendarService.EventPage(emptyList()))
        val store = FakeStore(mutableListOf(localRow(7, null, "كل شهر", synced).copy(recurrence = "MONTHLY")))
        run(service, store)
        assertEquals("RRULE:FREQ=MONTHLY", service.inserted.single().recurrence)
    }

    @Test
    fun theCursorGoogleSendsIsKept() {
        val service = FakeService(GoogleCalendarService.EventPage(emptyList(), nextSyncToken = "cursor-1"))
        val store = FakeStore(mutableListOf())
        val (_, next) = run(service, store)
        assertEquals("cursor-1", next)
    }
}
