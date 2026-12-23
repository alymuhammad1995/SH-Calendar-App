package com.shoughi.calendar.domain

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * One event as Google Calendar's API carries it.
 *
 * Only the fields this app actually keeps are read and written: the title, the two ends, the place,
 * the note, the repeat rule and the two timestamps that decide who wrote last. Everything else in
 * Google's event object is left alone rather than invented, so a round trip never pretends to know
 * something it does not.
 */
data class GoogleEvent(
    val id: String,
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int,
    val allDay: Boolean,
    val note: String? = null,
    val location: String? = null,
    /** The whole RRULE line Google keeps, e.g. "RRULE:FREQ=WEEKLY;UNTIL=20270301". */
    val recurrence: String? = null,
    /** Google's own modification time, in epoch milliseconds. */
    val updatedAt: Long = 0,
    /** True when Google says the event was deleted; the row is then a tombstone, not an event. */
    val cancelled: Boolean = false
)

object GoogleEventJson {

    private val DATE = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun parse(json: JSONObject, zone: ZoneId = ZoneId.systemDefault()): GoogleEvent? {
        val id = json.optString("id").takeIf { it.isNotBlank() } ?: return null
        val status = json.optString("status")
        val startObject = json.optJSONObject("start") ?: return null
        val endObject = json.optJSONObject("end")
        val allDay = startObject.has("date") && !startObject.has("dateTime")
        val start = if (allDay) {
            runCatching { LocalDate.parse(startObject.getString("date")).atStartOfDay() }.getOrNull()
        } else {
            runCatching {
                OffsetDateTime.parse(startObject.getString("dateTime")).atZoneSameInstant(zone).toLocalDateTime()
            }.getOrNull() ?: runCatching {
                LocalDateTime.parse(startObject.getString("dateTime"))
            }.getOrNull()
        } ?: return null
        val end = endObject?.let {
            if (allDay) runCatching { LocalDate.parse(it.optString("date")).atStartOfDay() }.getOrNull()
            else runCatching {
                OffsetDateTime.parse(it.optString("dateTime")).atZoneSameInstant(zone).toLocalDateTime()
            }.getOrNull()
        }
        val minutes = if (end != null) {
            java.time.Duration.between(start, end).toMinutes().toInt().coerceAtLeast(0)
        } else 0
        return GoogleEvent(
            id = id,
            title = json.optString("summary"),
            start = start,
            durationMinutes = if (allDay) 0 else minutes,
            allDay = allDay,
            note = json.optString("description").takeIf { it.isNotBlank() },
            location = json.optString("location").takeIf { it.isNotBlank() },
            recurrence = json.optJSONArray("recurrence")?.let { array ->
                (0 until array.length()).map { array.optString(it) }
                    .firstOrNull { it.uppercase().startsWith("RRULE") }
            },
            updatedAt = runCatching {
                OffsetDateTime.parse(json.optString("updated")).toInstant().toEpochMilli()
            }.getOrDefault(0),
            cancelled = status == "cancelled"
        )
    }

    /** The body of an insert or an update: only the fields this app owns. */
    fun toJson(event: GoogleEvent, zone: ZoneId = ZoneId.systemDefault()): JSONObject = JSONObject().apply {
        put("summary", event.title)
        val startObject = JSONObject()
        val endObject = JSONObject()
        if (event.allDay) {
            startObject.put("date", event.start.toLocalDate().toString())
            endObject.put("date", event.start.toLocalDate().plusDays(1).toString())
        } else {
            startObject.put("dateTime", event.start.atZone(zone).toOffsetDateTime().toString())
            startObject.put("timeZone", zone.id)
            val end = event.start.plusMinutes(event.durationMinutes.toLong())
            endObject.put("dateTime", end.atZone(zone).toOffsetDateTime().toString())
            endObject.put("timeZone", zone.id)
        }
        put("start", startObject)
        put("end", endObject)
        event.location?.let { put("location", it) }
        event.note?.let { put("description", it) }
        event.recurrence?.let { put("recurrence", JSONArray().put(it)) }
    }

    /** Reads a list response: `{"items": [...]}`. */
    fun parseList(body: String, zone: ZoneId = ZoneId.systemDefault()): List<GoogleEvent> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let { parse(it, zone) }
        }
    }
}
