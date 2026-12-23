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
    /** How many lanes the drawing divides the width into: never more than [EventLayout.MAX_LANES]. */
    val columnCount: Int,
    /** How many further events share this lane, drawn under it with an offset. */
    val hiddenBehind: Int = 0
)

object EventLayout {

    /** The most lanes an hour column is ever divided into; beyond this, events share a lane. */
    const val MAX_LANES = 3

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
            val raw = cluster.maxOf { it.column } + 1
            // Past a few lanes a week column is a sliver and a title has nowhere to go, so the width
            // stops dividing there and the extra events share the last lane, offset and counted.
            val lanes = raw.coerceAtMost(MAX_LANES)
            val perLane = cluster.groupingBy { it.column.coerceAtMost(lanes - 1) }.eachCount()
            cluster.forEach { event ->
                val lane = event.column.coerceAtMost(lanes - 1)
                result.add(event.copy(column = lane, columnCount = lanes, hiddenBehind = (perLane[lane] ?: 1) - 1))
            }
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
