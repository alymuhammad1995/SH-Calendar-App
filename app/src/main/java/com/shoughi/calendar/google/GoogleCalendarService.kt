package com.shoughi.calendar.google

import com.shoughi.calendar.domain.GoogleEvent
import com.shoughi.calendar.domain.GoogleEventJson
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.ZoneId

/**
 * The four things a sync needs from Google, as an interface so the engine can be tested without a
 * network and without an account.
 */
interface GoogleCalendarService {

    /** The events of one calendar, optionally only what changed since [syncToken]. */
    suspend fun events(token: String, calendarId: String, syncToken: String? = null): EventPage

    suspend fun insertEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent

    suspend fun updateEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent

    suspend fun deleteEvent(token: String, calendarId: String, remoteId: String)

    data class EventPage(
        val events: List<GoogleEvent>,
        /** Google's cursor for the next incremental read; null when it did not send one. */
        val nextSyncToken: String? = null,
        /** True when the cursor expired and the caller has to read everything again. */
        val fullResyncRequired: Boolean = false
    )
}

/** The real thing: Google Calendar API v3 over HTTPS, with his access token. */
class HttpGoogleCalendarService(
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val base: String = "https://www.googleapis.com/calendar/v3"
) : GoogleCalendarService {

    override suspend fun events(token: String, calendarId: String, syncToken: String?): GoogleCalendarService.EventPage {
        val path = StringBuilder("/calendars/").append(encode(calendarId)).append("/events")
            .append("?maxResults=2500&singleEvents=false&showDeleted=true")
        if (syncToken != null) path.append("&syncToken=").append(encode(syncToken))
        val (code, body) = request(token, base + path, "GET", null)
        if (code == 410) return GoogleCalendarService.EventPage(emptyList(), null, fullResyncRequired = true)
        if (code !in 200..299) throw IOException("Google answered " + code + " for the event list")
        val root = JSONObject(body)
        return GoogleCalendarService.EventPage(
            events = GoogleEventJson.parseList(body, zone),
            nextSyncToken = root.optString("nextSyncToken").takeIf { it.isNotBlank() }
        )
    }

    override suspend fun insertEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent {
        val (code, body) = request(
            token, base + "/calendars/" + encode(calendarId) + "/events", "POST",
            GoogleEventJson.toJson(event, zone).toString()
        )
        if (code !in 200..299) throw IOException("Google answered " + code + " for the insert")
        return GoogleEventJson.parse(JSONObject(body), zone) ?: event
    }

    override suspend fun updateEvent(token: String, calendarId: String, event: GoogleEvent): GoogleEvent {
        val (code, body) = request(
            token,
            base + "/calendars/" + encode(calendarId) + "/events/" + encode(event.id),
            "PUT", GoogleEventJson.toJson(event, zone).toString()
        )
        if (code !in 200..299) throw IOException("Google answered " + code + " for the update")
        return GoogleEventJson.parse(JSONObject(body), zone) ?: event
    }

    override suspend fun deleteEvent(token: String, calendarId: String, remoteId: String) {
        val (code, _) = request(
            token, base + "/calendars/" + encode(calendarId) + "/events/" + encode(remoteId), "DELETE", null
        )
        // 410 is Google saying it is already gone, which is the outcome a delete wants.
        if (code !in 200..299 && code != 410) throw IOException("Google answered " + code + " for the delete")
    }

    private fun request(token: String, url: String, method: String, body: String?): Pair<Int, String> {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Authorization", "Bearer " + token)
            setRequestProperty("Accept", "application/json")
            connectTimeout = 20_000
            readTimeout = 30_000
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            body?.let { payload -> connection.outputStream.use { out -> out.write(payload.toByteArray(Charsets.UTF_8)) } }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return code to text
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
