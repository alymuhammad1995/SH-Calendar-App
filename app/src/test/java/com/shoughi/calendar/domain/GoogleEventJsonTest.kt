package com.shoughi.calendar.domain

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** Google's event JSON in and out, in the phone's own clock. */
class GoogleEventJsonTest {

    private val zone = ZoneId.of("Africa/Cairo")

    @Test
    fun aTimedEventIsReadAtThePhonesOwnHour() {
        val json = JSONObject(
            """
            {"id":"abc123","status":"confirmed","summary":"اجتماع",
             "start":{"dateTime":"2026-12-24T07:30:00Z","timeZone":"UTC"},
             "end":{"dateTime":"2026-12-24T09:00:00Z","timeZone":"UTC"},
             "location":"المكتب","description":"ملاحظة",
             "updated":"2026-12-23T10:00:00.000Z",
             "recurrence":["RRULE:FREQ=WEEKLY;UNTIL=20270301T000000Z"]}
            """.trimIndent()
        )
        val event = GoogleEventJson.parse(json, zone)!!
        assertEquals("abc123", event.id)
        assertEquals("اجتماع", event.title)
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 30), event.start)
        assertEquals(90, event.durationMinutes)
        assertEquals("المكتب", event.location)
        assertEquals("ملاحظة", event.note)
        assertEquals("RRULE:FREQ=WEEKLY;UNTIL=20270301T000000Z", event.recurrence)
        assertTrue(event.updatedAt > 0)
    }

    @Test
    fun anAllDayEventIsADate() {
        val json = JSONObject(
            """{"id":"d1","summary":"إجازة","start":{"date":"2026-12-31"},"end":{"date":"2027-01-01"}}"""
        )
        val event = GoogleEventJson.parse(json, zone)!!
        assertTrue(event.allDay)
        assertEquals(LocalDateTime.of(2026, 12, 31, 0, 0), event.start)
        assertEquals(0, event.durationMinutes)
    }

    @Test
    fun aCancelledEventIsATombstone() {
        val json = JSONObject("""{"id":"x","status":"cancelled","start":{"date":"2026-12-31"}}""")
        assertTrue(GoogleEventJson.parse(json, zone)!!.cancelled)
    }

    @Test
    fun anEventWithNoIdOrNoStartIsSkipped() {
        assertNull(GoogleEventJson.parse(JSONObject("""{"summary":"بلا معرّف"}"""), zone))
        assertNull(GoogleEventJson.parse(JSONObject("""{"id":"y"}"""), zone))
    }

    @Test
    fun whatWeWriteIsWhatGoogleReadsBack() {
        val event = GoogleEvent(
            id = "ignored-on-write",
            title = "قهوة",
            start = LocalDateTime.of(2026, 12, 24, 11, 0),
            durationMinutes = 45,
            allDay = false,
            note = "مع سارة",
            location = "الزمالك"
        )
        val body = GoogleEventJson.toJson(event, zone)
        assertEquals("قهوة", body.getString("summary"))
        assertEquals("الزمالك", body.getString("location"))
        val start = body.getJSONObject("start").getString("dateTime")
        assertTrue("the hour is written with its offset: " + start, start.startsWith("2026-12-24T11:00"))
        val end = body.getJSONObject("end").getString("dateTime")
        assertTrue(end.startsWith("2026-12-24T11:45"))
    }

    @Test
    fun aListResponseReadsEveryItemAndSkipsTheBrokenOnes() {
        val body = """
            {"items":[
              {"id":"a","summary":"واحد","start":{"date":"2026-12-24"},"end":{"date":"2026-12-25"}},
              {"summary":"بلا معرّف","start":{"date":"2026-12-24"}},
              {"id":"b","summary":"اثنان","start":{"date":"2026-12-26"},"end":{"date":"2026-12-27"}}
            ]}
        """.trimIndent()
        val events = GoogleEventJson.parseList(body, zone)
        assertEquals(listOf("a", "b"), events.map { it.id })
    }
}
