package com.shoughi.calendar.domain

import java.time.LocalDate

/**
 * The whole-day events of one week, laid out as bars across the columns.
 *
 * A week is drawn as seven columns, and a trip that runs from Tuesday to Thursday is one bar that
 * covers three of them rather than three separate chips. Bars that would sit on top of each other
 * move down a lane, and the week is only so tall, so a lane limit decides when the rest is a count.
 */
object WeekBars {

    /** One bar: which column it starts at, how many columns it covers, and which lane it sits in. */
    data class Bar(val event: EventRef, val startIndex: Int, val span: Int, val lane: Int)

    /**
     * The bars for a week, at most [lanes] deep.
     *
     * A bar that began before the week or ends after it is clamped to the columns on screen: it runs
     * to the edge, which is how a person reads "and it carries on".
     */
    fun layout(events: List<EventRef>, days: List<LocalDate>, lanes: Int = 2): List<Bar> {
        if (days.isEmpty() || lanes <= 0) return emptyList()
        val first = days.first()
        val last = days.last()
        val placed = mutableListOf<Bar>()
        val candidates = events
            .filter { it.allDay && it.covers(first).or(it.covers(last)).or(days.any { day -> it.covers(day) }) }
            .sortedWith(compareBy({ maxOf(it.start.toLocalDate(), first) }, { it.start }, { it.id }))
        for (event in candidates) {
            val from = maxOf(event.start.toLocalDate(), first)
            val to = minOf(event.lastDay, last)
            val startIndex = days.indexOf(from)
            val endIndex = days.indexOf(to)
            if (startIndex < 0 || endIndex < 0) continue
            val span = endIndex - startIndex + 1
            val lane = (0 until lanes).firstOrNull { candidate ->
                placed.none { bar ->
                    bar.lane == candidate &&
                        bar.startIndex < startIndex + span &&
                        startIndex < bar.startIndex + bar.span
                }
            } ?: continue
            placed.add(Bar(event, startIndex, span, lane))
        }
        return placed
    }

    /** How many whole-day events the week holds that did not fit in its lanes. */
    fun hidden(events: List<EventRef>, days: List<LocalDate>, lanes: Int = 2): Int {
        if (days.isEmpty()) return 0
        val covering = events.count { event ->
            event.allDay && days.any { day -> event.covers(day) }
        }
        return (covering - layout(events, days, lanes).size).coerceAtLeast(0)
    }
}
