package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalDateTime

/** One event placed on a day's hour grid, with the column it occupies when events overlap. */
data class LaidOutEvent(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val column: Int,
    val columnCount: Int
)

object EventLayout {

    /**
     * Groups events that overlap into clusters and spreads each cluster across columns. Every event
     * keeps its own length, so a half-hour errand and a two-hour block do not draw at the same
     * height, and an event that ends before the next one starts no longer looks as if it overlaps.
     */
    fun layout(events: List<EventRef>): List<LaidOutEvent> {
        if (events.isEmpty()) return emptyList()
        val sorted = events.sortedWith(compareBy({ it.start }, { it.id }))
        val result = mutableListOf<LaidOutEvent>()
        var cluster = mutableListOf<LaidOutEvent>()
        var clusterEnd: LocalDateTime? = null

        fun flush() {
            if (cluster.isEmpty()) return
            val count = cluster.maxOf { it.column } + 1
            cluster.forEach { result.add(it.copy(columnCount = count)) }
            cluster = mutableListOf()
            clusterEnd = null
        }

        sorted.forEach { event ->
            val end = event.end
            val boundary = clusterEnd
            if (boundary != null && event.start.isAfter(boundary)) flush()
            val usedColumns = cluster.filter { it.end.isAfter(event.start) }.map { it.column }.toSet()
            var column = 0
            while (column in usedColumns) column++
            cluster.add(LaidOutEvent(event.id, event.title, event.start, end, column, 1))
            if (clusterEnd == null || end.isAfter(clusterEnd)) clusterEnd = end
        }
        flush()
        return result
    }

    /** The timed events on a day, which are the only ones an hour grid can draw. */
    fun forDay(events: List<EventRef>, date: LocalDate): List<LaidOutEvent> =
        layout(events.filter { !it.allDay && it.start.toLocalDate() == date })

    /** The whole-day events covering a day, in the order they are read. */
    fun allDayFor(events: List<EventRef>, date: LocalDate): List<EventRef> =
        events.filter { it.allDay && it.covers(date) }.sortedBy { it.title }

    /** True when something on this day is timed, which is when the grid has something to draw. */
    fun hasTimed(events: List<EventRef>, date: LocalDate): Boolean =
        events.any { !it.allDay && it.start.toLocalDate() == date }
}
