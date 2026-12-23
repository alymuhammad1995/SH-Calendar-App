package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The backup file: one JSON object holding every calendar and every event, with a format version so
 * a later change to the shape can be recognised instead of silently misread.
 *
 * Restoring replaces what is on the phone with what is in the file. Replacing cannot duplicate an
 * event, and the round trip is what the tests assert: what goes in comes out, with the same count,
 * the same times, the same reminders and the same calendars.
 */
object CalendarBackup {

    const val FORMAT_VERSION = 1
    const val FILE_NAME = "sh-calendar-backup.json"

    data class Backup(
        val version: Int,
        val calendars: List<CalendarInfo>,
        val events: List<CalendarEvent>,
        /** The sighting shift, so a restore puts his Hijri dates back the way they were. */
        val hijriAdjustment: Int = 0
    )

    fun encode(
        calendars: List<CalendarInfo>,
        events: List<CalendarEvent>,
        hijriAdjustment: Int = 0
    ): String {
        val root = JSONObject()
        root.put("app", "SH-Calendar")
        root.put("version", FORMAT_VERSION)
        root.put("hijriAdjustment", hijriAdjustment)
        root.put("exportedAt", LocalDateTime.now().toString())

        val calendarArray = JSONArray()
        calendars.forEach { calendar ->
            calendarArray.put(
                JSONObject()
                    .put("id", calendar.id)
                    .put("name", calendar.name)
                    .put("color", calendar.colorArgb)
                    .put("visible", calendar.visible)
                    // A calendar's default reminder is a choice he made; a restore that dropped it
                    // would quietly put every calendar back to ten minutes before.
                    .put("defaultReminderMinutes", calendar.defaultReminderMinutes ?: JSONObject.NULL)
            )
        }
        root.put("calendars", calendarArray)

        val eventArray = JSONArray()
        events.forEach { event ->
            eventArray.put(
                JSONObject()
                    .put("id", event.id)
                    .put("title", event.title)
                    .put("start", event.start.toString())
                    .put("durationMinutes", event.durationMinutes)
                    .put("allDay", event.allDay)
                    .put("note", event.note ?: org.json.JSONObject.NULL)
                    .put("location", event.location ?: org.json.JSONObject.NULL)
                    .put("reminders", JSONArray(event.reminders))
                    .put("calendarId", event.calendarId)
                    .put("recurrence", event.recurrence.name)
                    .put("recurrenceBasis", event.recurrenceBasis.key)
                    .put("exceptions", JSONArray(event.exceptions.map { it.toString() }))
                    .put("until", event.until?.toString())
            )
        }
        root.put("events", eventArray)
        return root.toString(2)
    }

    /** Null when the text is not a backup this version can read; never a half-read backup. */
    fun decode(text: String): Backup? = runCatching {
        val root = JSONObject(text)
        val version = root.optInt("version", -1)
        if (version != FORMAT_VERSION) return null

        val calendars = mutableListOf<CalendarInfo>()
        val calendarArray = root.optJSONArray("calendars") ?: JSONArray()
        for (index in 0 until calendarArray.length()) {
            val item = calendarArray.getJSONObject(index)
            calendars.add(
                CalendarInfo(
                    id = item.getLong("id"),
                    name = item.getString("name"),
                    colorArgb = item.getLong("color"),
                    visible = item.optBoolean("visible", true),
                    defaultReminderMinutes = if (item.isNull("defaultReminderMinutes")) {
                        null
                    } else {
                        item.optInt("defaultReminderMinutes", 10)
                    }
                )
            )
        }

        val events = mutableListOf<CalendarEvent>()
        val eventArray = root.optJSONArray("events") ?: JSONArray()
        for (index in 0 until eventArray.length()) {
            val item = eventArray.getJSONObject(index)
            val reminders = mutableListOf<Int>()
            item.optJSONArray("reminders")?.let { array ->
                for (i in 0 until array.length()) reminders.add(array.getInt(i))
            }
            val exceptions = mutableSetOf<LocalDate>()
            item.optJSONArray("exceptions")?.let { array ->
                for (i in 0 until array.length()) {
                    runCatching { LocalDate.parse(array.getString(i)) }.getOrNull()?.let { exceptions.add(it) }
                }
            }
            events.add(
                CalendarEvent(
                    id = item.getLong("id"),
                    title = item.getString("title"),
                    start = LocalDateTime.parse(item.getString("start")),
                    durationMinutes = item.optInt("durationMinutes", 60),
                    allDay = item.optBoolean("allDay", false),
                    note = item.textOrNull("note"),
                    location = item.textOrNull("location"),
                    reminders = reminders,
                    calendarId = item.optLong("calendarId", 1L),
                    recurrence = Recurrence.fromStorage(item.optString("recurrence", "NONE")),
                    recurrenceBasis = RecurrenceBasis.from(item.optString("recurrenceBasis", "gregorian")),
                    exceptions = exceptions,
                    until = item.textOrNull("until")?.let {
                        runCatching { LocalDate.parse(it) }.getOrNull()
                    }
                )
            )
        }
        Backup(
            version = version,
            calendars = calendars,
            events = events,
            hijriAdjustment = root.optInt("hijriAdjustment", 0).coerceIn(-2, 2)
        )
    }.getOrNull()

    /**
     * A field that was written as JSON null. `optString` turns that null into the four letters
     * "null", so an event with no note came back from a restore carrying the word null in its note
     * field. Reading it this way keeps a missing note missing.
     */
    private fun JSONObject.textOrNull(key: String): String? =
        if (isNull(key)) null else optString(key, "").ifBlank { null }
}
