package com.shoughi.calendar.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Who is coming, and what they said.
 *
 * There is no server behind this app and no calendar account to send an invitation from, so an
 * invitation here is a record he keeps rather than a message that leaves the phone: he adds the
 * people, and the answer each one gave is written beside the name. Sharing the event as text is the
 * way it actually reaches them, and the list is what he checks when the day comes.
 */
object Attendees {

    /** The most people one event may carry: more than this is a meeting with a list, not a diary. */
    const val MAX = 50

    data class Person(val name: String, val status: AttendeeStatus)

    fun parse(stored: String): List<Person> {
        if (stored.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(stored)
            (0 until array.length()).mapNotNull { index ->
                val row = array.optJSONObject(index) ?: return@mapNotNull null
                val name = row.optString("name").trim()
                if (name.isEmpty()) null
                else Person(name, AttendeeStatus.from(row.optString("status")))
            }.take(MAX)
        }.getOrDefault(emptyList())
    }

    fun encode(people: List<Person>): String {
        if (people.isEmpty()) return ""
        val array = JSONArray()
        people.take(MAX).forEach { person ->
            array.put(JSONObject().put("name", person.name).put("status", person.status.key))
        }
        return array.toString()
    }
}

/** What an invited person answered. */
enum class AttendeeStatus(val key: String) {
    INVITED("invited"),
    ACCEPTED("accepted"),
    MAYBE("maybe"),
    DECLINED("declined");

    /** The next answer in the ring, which is how one tap records what he was told. */
    fun next(): AttendeeStatus = entries[(ordinal + 1) % entries.size]

    companion object {
        fun from(key: String?): AttendeeStatus = entries.firstOrNull { it.key == key } ?: INVITED
    }
}
