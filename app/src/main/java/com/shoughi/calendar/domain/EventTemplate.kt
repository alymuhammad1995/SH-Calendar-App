package com.shoughi.calendar.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * The shape of an appointment, kept so it can be made again in one tap.
 *
 * A template is not an event: it has no day and no time, because the whole point of "the dentist" is
 * that the dentist is on a different day every time. What it keeps is everything that is the same
 * each time — what it is called, how long it takes, which calendar it belongs to, when to be reminded,
 * and where.
 */
data class EventTemplate(
    val name: String,
    val durationMinutes: Int = 60,
    val allDay: Boolean = false,
    val calendarId: Long = 1,
    val reminders: List<Int> = emptyList(),
    val location: String? = null,
    val note: String? = null,
    val url: String? = null
) {
    companion object {

        /** Templates are kept as a small JSON list, which is the whole storage this needs. */
        fun encodeAll(templates: List<EventTemplate>): String {
            val array = JSONArray()
            templates.forEach { template ->
                array.put(
                    JSONObject().apply {
                        put("name", template.name)
                        put("duration", template.durationMinutes)
                        put("allDay", template.allDay)
                        put("calendarId", template.calendarId)
                        put("reminders", JSONArray(template.reminders))
                        template.location?.let { put("location", it) }
                        template.note?.let { put("note", it) }
                        template.url?.let { put("url", it) }
                    }
                )
            }
            return array.toString()
        }

        fun decodeAll(raw: String?): List<EventTemplate> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).mapNotNull { index ->
                    val json = array.optJSONObject(index) ?: return@mapNotNull null
                    val name = json.optString("name").trim()
                    if (name.isEmpty()) return@mapNotNull null
                    val reminders = json.optJSONArray("reminders")?.let { list ->
                        (0 until list.length()).map { list.optInt(it) }
                    } ?: emptyList()
                    EventTemplate(
                        name = name,
                        durationMinutes = json.optInt("duration", 60),
                        allDay = json.optBoolean("allDay", false),
                        calendarId = json.optLong("calendarId", 1L),
                        reminders = reminders,
                        location = json.optString("location").takeIf { it.isNotBlank() },
                        note = json.optString("note").takeIf { it.isNotBlank() },
                        url = json.optString("url").takeIf { it.isNotBlank() }
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}

/** Where templates are kept: the same preferences file as the other settings. */
object EventTemplates {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "event-templates"

    fun get(context: android.content.Context): List<EventTemplate> =
        EventTemplate.decodeAll(
            context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                .getString(KEY, null)
        )

    fun set(context: android.content.Context, templates: List<EventTemplate>) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit()
            .putString(KEY, EventTemplate.encodeAll(templates))
            .apply()
    }

    /** Adding one with a name already used replaces it, which is how a template gets corrected. */
    fun add(context: android.content.Context, template: EventTemplate): List<EventTemplate> {
        val current = get(context).filterNot { it.name == template.name } + template
        set(context, current)
        return current
    }

    fun remove(context: android.content.Context, name: String): List<EventTemplate> {
        val current = get(context).filterNot { it.name == name }
        set(context, current)
        return current
    }
}
