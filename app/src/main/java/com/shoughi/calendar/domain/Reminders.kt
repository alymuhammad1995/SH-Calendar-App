package com.shoughi.calendar.domain

/**
 * The reminder offsets an event carries, in minutes before it starts. An event can remind more
 * than once: ten minutes before and an hour before, say. The extras live in one comma separated
 * column, so the list survives a round trip through the database without a second table.
 */
object Reminders {

    val DEFAULT = listOf(10)

    /** The most alarms one event may arm. Eight covers every combination the sheet offers. */
    const val MAX = 8

    fun parse(stored: String): List<Int> = stored.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it >= 0 }
        .distinct()
        .sorted()
        .take(MAX)

    fun encode(offsets: List<Int>): String = offsets
        .filter { it >= 0 }
        .distinct()
        .sorted()
        .take(MAX)
        .joinToString(",")
}
