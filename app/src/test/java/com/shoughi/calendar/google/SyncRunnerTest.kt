package com.shoughi.calendar.google

import com.shoughi.calendar.data.EventEntity
import com.shoughi.calendar.domain.GoogleEvent
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pass over every linked calendar: where it reads from, what it records, and what it leaves
 * alone when something fails.
 */
class SyncRunnerTest {

    private val zone = ZoneId.of("Africa/Cairo")

    private class FakeService(
        private val pages: MutableList<GoogleCalendarService.EventPage> = mutableListOf(),
        private val failOn: String? = null
    ) : GoogleCalendarService {
        val asked = mutableListOf<Pair<String, String?>>()

        override suspend fun events(token: String, calendarId: String, syncToken: String?): GoogleCalendarService.EventPage {
            asked += calendarId to syncToken
            if (calendarId == failOn) error("Google answered 500")
            return pages.removeFirstOrNull() ?: GoogleCalendarService.EventPage(emptyList(), null)
        }

        override suspend fun insertEvent(token: String, calendarId: String, event: GoogleEvent) =
            event.copy(id = "new-" + event.title)

        override suspend fun updateEvent(token: String, calendarId: String, event: GoogleEvent) = event
        override suspend fun deleteEvent(token: String, calendarId: String, remoteId: String) = Unit
    }

    private class FakeStore : SyncStore {
        val rows = mutableListOf<EventEntity>()
        override suspend fun events(calendarId: Long) = rows.filter { it.calendarId == calendarId }
        override suspend fun upsert(event: EventEntity): Long {
            val id = if (event.id == 0L) (rows.size + 1).toLong() else event.id
            rows.removeAll { it.id == id }
            rows += event.copy(id = id)
            return id
        }
        override suspend fun delete(id: Long) { rows.removeAll { it.id == id } }
        override suspend fun setRemoteId(id: Long, remoteId: String) {
            val at = rows.indexOfFirst { it.id == id }
            if (at >= 0) rows[at] = rows[at].copy(remoteId = remoteId)
        }
    }

    private class FakeMarks : SyncMarks {
        val at = mutableMapOf<String, Long>()
        val token = mutableMapOf<String, String?>()
        override fun lastSyncAt(googleCalendarId: String) = at[googleCalendarId] ?: 0L
        override fun syncToken(googleCalendarId: String) = token[googleCalendarId]
        override fun record(googleCalendarId: String, at: Long, token: String?) {
            this.at[googleCalendarId] = at
            this.token[googleCalendarId] = token
        }
    }

    private fun event(id: String, title: String, updatedAt: Long) = GoogleEvent(
        id = id,
        title = title,
        start = LocalDateTime.of(2026, 12, 24, 9, 0),
        durationMinutes = 60,
        allDay = false,
        updatedAt = updatedAt
    )

    @Test
    fun theSecondPassReadsFromWhereTheFirstLeftOff() = runBlocking {
        val service = FakeService(
            mutableListOf(
                GoogleCalendarService.EventPage(listOf(event("a", "مراجعة", 1_000)), nextSyncToken = "cursor-1"),
                GoogleCalendarService.EventPage(emptyList(), nextSyncToken = "cursor-2")
            )
        )
        val marks = FakeMarks()
        val runner = SyncRunner(service, FakeStore(), marks, zone) { 5_000L }

        runner.run("token", listOf(SyncRunner.Link(1, "primary")))
        assertEquals(listOf("primary" to null), service.asked)

        runner.run("token", listOf(SyncRunner.Link(1, "primary")))
        assertEquals(listOf("primary" to null, "primary" to "cursor-1"), service.asked)
        assertEquals("cursor-2", marks.token["primary"])
        assertEquals(5_000L, marks.at["primary"])
    }

    @Test
    fun anExpiredCursorIsReadAgainInTheSamePass() = runBlocking {
        val service = FakeService(
            mutableListOf(
                GoogleCalendarService.EventPage(emptyList(), null, fullResyncRequired = true),
                GoogleCalendarService.EventPage(listOf(event("a", "مراجعة", 1_000)), nextSyncToken = "fresh")
            )
        )
        val store = FakeStore()
        val marks = FakeMarks()
        marks.token["primary"] = "expired"

        val outcome = SyncRunner(service, store, marks, zone) { 1L }
            .run("token", listOf(SyncRunner.Link(1, "primary")))

        assertEquals(listOf("primary" to "expired", "primary" to null), service.asked)
        assertTrue("the pass has to say it was a full read", outcome.report.fullResync)
        assertEquals("the event from the full read has to land", 1, outcome.report.pulled)
        assertEquals("fresh", marks.token["primary"])
    }

    @Test
    fun aFailedCalendarDoesNotMoveItsMarks() = runBlocking {
        val service = FakeService(
            mutableListOf(GoogleCalendarService.EventPage(emptyList(), nextSyncToken = "first")),
            failOn = "broken"
        )
        val marks = FakeMarks()
        marks.token["broken"] = "keep-me"
        val runner = SyncRunner(service, FakeStore(), marks, zone) { 9L }

        val failure = runCatching {
            runner.run(
                "token",
                listOf(SyncRunner.Link(1, "primary"), SyncRunner.Link(2, "broken"))
            )
        }

        assertTrue("the failure has to reach the caller", failure.isFailure)
        assertEquals("the calendar that finished keeps its new cursor", "first", marks.token["primary"])
        assertEquals("the calendar that failed keeps the cursor it had", "keep-me", marks.token["broken"])
        assertNull("and no finish time is claimed for it", marks.at["broken"])
    }

    @Test
    fun everyCalendarAddsUp() = runBlocking {
        val service = FakeService(
            mutableListOf(
                GoogleCalendarService.EventPage(listOf(event("a", "أ", 1)), "one"),
                GoogleCalendarService.EventPage(listOf(event("b", "ب", 1), event("c", "ج", 1)), "two")
            )
        )
        val outcome = SyncRunner(service, FakeStore(), FakeMarks(), zone) { 1L }
            .run("token", listOf(SyncRunner.Link(1, "primary"), SyncRunner.Link(2, "work")))

        assertEquals(3, outcome.report.pulled)
    }
}
