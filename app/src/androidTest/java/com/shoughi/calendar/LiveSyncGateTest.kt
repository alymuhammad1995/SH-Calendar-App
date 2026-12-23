package com.shoughi.calendar

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.data.EventEntity
import com.shoughi.calendar.domain.GoogleEvent
import com.shoughi.calendar.google.HttpGoogleCalendarService
import com.shoughi.calendar.google.SyncEngine
import com.shoughi.calendar.google.SyncStore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The live-sync gate: the only test in this project that talks to a real Google account.
 *
 * It never touches his calendars. It creates one calendar of its own, named for the run, does all
 * four things a sync has to do inside it - create, edit, a repeating series, and a deletion in each
 * direction - and then deletes that calendar. Before and after, it compares the account's calendar
 * list, and fails if anything outside its own calendar appeared or disappeared.
 *
 * It is skipped unless a token is handed to the run, because a gate that cannot run is better than a
 * gate that pretends it did:
 *
 *   adb shell am instrument -w \
 *     -e class com.shoughi.calendar.LiveSyncGateTest \
 *     -e googleToken <access token with the calendar scope> \
 *     com.shoughi.calendar.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4::class)
class LiveSyncGateTest {

    private val zone: ZoneId = ZoneId.systemDefault()

    private val token: String? by lazy {
        InstrumentationRegistry.getArguments().getString("googleToken")
    }

    private class MemoryStore(val rows: MutableList<EventEntity> = mutableListOf()) : SyncStore {
        var nextId = 1L
        override suspend fun events(calendarId: Long) = rows.filter { it.calendarId == calendarId }
        override suspend fun upsert(event: EventEntity): Long {
            val id = if (event.id == 0L) nextId++ else event.id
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

    @Test
    fun aFullRoundTripInACalendarOfItsOwnAndNothingElseMoves() = runBlocking {
        val accessToken = token
        // A run that was asked to prove the gate must fail when it has no token, not skip quietly:
        // a skipped gate is not a proven gate.
        val required = InstrumentationRegistry.getArguments().getString("requireToken") == "true"
        if (required) {
            assertTrue("this run required a token and none was given", accessToken != null)
        }
        assumeTrue("no googleToken was passed, so the live gate did not run", accessToken != null)
        val service = HttpGoogleCalendarService(zone)

        val calendarsBefore = calendarIds(accessToken!!)
        val testCalendar = createCalendar(accessToken, "SH-Calendar sync test " + System.currentTimeMillis())
        try {
            val store = MemoryStore()
            val engine = SyncEngine(service, store, zone)

            // 1. create here, up to Google
            store.upsert(
                EventEntity(
                    title = "اختبار المزامنة",
                    startAt = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0)
                        .atZone(zone).toInstant().toEpochMilli(),
                    durationMinutes = 45,
                    calendarId = 1
                )
            )
            val (first, _) = engine.sync(accessToken, testCalendar, 1, 0)
            assertEquals("the new event goes up", 1, first.pushed)
            assertEquals(1, eventsIn(accessToken, testCalendar).size)

            // 2. an edit made on Google comes down
            val remoteId = store.rows.single().remoteId!!
            service.updateEvent(
                accessToken, testCalendar,
                GoogleEvent(
                    id = remoteId, title = "اتعدل على جوجل",
                    start = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
                    durationMinutes = 30, allDay = false
                )
            )
            val (second, _) = engine.sync(accessToken, testCalendar, 1, System.currentTimeMillis() - 1, null)
            assertTrue("the edit comes down", second.pulled >= 1)
            assertEquals("اتعدل على جوجل", store.rows.single().title)

            // 3. a repeating series stays one series, both ways
            store.upsert(
                EventEntity(
                    title = "سلسلة أسبوعية",
                    startAt = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0)
                        .atZone(zone).toInstant().toEpochMilli(),
                    durationMinutes = 30,
                    calendarId = 1,
                    recurrence = "WEEKLY"
                )
            )
            engine.sync(accessToken, testCalendar, 1, System.currentTimeMillis() - 1, null)
            val series = eventsIn(accessToken, testCalendar).filter { it.recurrence != null }
            assertEquals("the series is one event on Google, not many", 1, series.size)
            assertTrue(series.single().recurrence!!.contains("WEEKLY"))

            // 4. a delete made here travels up, and the row goes with it
            // A row that came from Google is tombstoned, not removed: that is how the app deletes it
            // (EventRepository.delete), and it is what lets the deletion reach Google at all. Removing
            // the row first leaves nothing to send, which is what this step used to do.
            val doomed = store.rows.first { it.remoteId != null }
            val doomedRemote = doomed.remoteId
            val at = store.rows.indexOfFirst { it.id == doomed.id }
            store.rows[at] = store.rows[at].copy(deletedAt = System.currentTimeMillis())
            val (fourth, _) = engine.sync(accessToken, testCalendar, 1, System.currentTimeMillis() - 1, null)
            assertEquals("the deletion goes up", 1, fourth.deletedThere)
            assertTrue("the row goes once Google has been told", store.rows.none { it.id == doomed.id })
            assertTrue(eventsIn(accessToken, testCalendar).none { it.id == doomedRemote })

            // 5. a delete made on Google comes down
            val survivor = store.rows.firstOrNull { it.remoteId != null }
            if (survivor != null) {
                service.deleteEvent(accessToken, testCalendar, survivor.remoteId!!)
                val (fifth, _) = engine.sync(accessToken, testCalendar, 1, System.currentTimeMillis() - 1, null)
                assertTrue("the deletion comes down", fifth.deletedHere >= 1)
            }
        } finally {
            deleteCalendar(accessToken, testCalendar)
        }

        assertEquals(
            "no calendar outside the test one may appear or disappear",
            calendarsBefore.sorted(), calendarIds(accessToken).sorted()
        )
    }

    private fun calendarIds(token: String): List<String> {
        val (code, body) = request(
            token, "https://www.googleapis.com/calendar/v3/users/me/calendarList?maxResults=250", "GET", null
        )
        check(code in 200..299) { "the calendar list answered " + code }
        val items = JSONObject(body).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { items.optJSONObject(it)?.optString("id") }
    }

    private fun createCalendar(token: String, name: String): String {
        val (code, body) = request(
            token, "https://www.googleapis.com/calendar/v3/calendars", "POST",
            JSONObject().put("summary", name).toString()
        )
        check(code in 200..299) { "creating the test calendar answered " + code }
        return JSONObject(body).getString("id")
    }

    private fun deleteCalendar(token: String, id: String) {
        request(
            token,
            "https://www.googleapis.com/calendar/v3/calendars/" + URLEncoder.encode(id, "UTF-8"),
            "DELETE", null
        )
    }

    private suspend fun eventsIn(token: String, calendarId: String): List<GoogleEvent> =
        HttpGoogleCalendarService(zone).events(token, calendarId).events.filter { !it.cancelled }

    private fun request(token: String, url: String, method: String, body: String?): Pair<Int, String> {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Authorization", "Bearer " + token)
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (body != null) doOutput = true
        }
        return try {
            body?.let { payload ->
                connection.outputStream.use { out -> out.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }
}
