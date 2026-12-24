package com.shoughi.calendar.domain

import java.time.Duration
import java.time.LocalDateTime

/**
 * What a drag does to an event's time. The grid draws one hour every [hourRowDp] dp, so a vertical
 * drag converts to minutes and snaps to a quarter of an hour: a calendar that leaves an event at
 * 3:07 pm is a calendar that has to be corrected by hand afterwards.
 */
object EventDrag {

    const val STEP_MINUTES = 15

    /** How many minutes a drag of [dragDp] is worth, rounded to the nearest step. */
    fun minutesFor(dragDp: Float, hourRowDp: Float): Int {
        if (hourRowDp <= 0f) return 0
        val raw = dragDp / hourRowDp * 60f
        return (Math.round(raw / STEP_MINUTES) * STEP_MINUTES).toInt()
    }

    /**
     * Moving keeps an event on its own day. A drag that runs past midnight stops at the last quarter
     * of the day, so an event never silently lands on a date the reader is not looking at.
     */
    fun movedStart(start: LocalDateTime, minutes: Int): LocalDateTime {
        val dayStart = start.toLocalDate().atStartOfDay()
        val lastSlot = dayStart.plusDays(1).minusMinutes(STEP_MINUTES.toLong())
        val target = start.plusMinutes(minutes.toLong())
        return when {
            target.isBefore(dayStart) -> dayStart
            target.isAfter(lastSlot) -> lastSlot
            else -> target
        }
    }

    /**
     * A stretch drawn on empty space, turned into the event it would become: where it starts in
     * minutes from midnight, and how long it runs. Both ends snap to the quarter hour, the drag may
     * go either way, and the result is never shorter than one step or longer than the rest of the day.
     */
    fun createdRange(fromMinutes: Float, toMinutes: Float): Pair<Int, Int> {
        val a = snap(fromMinutes)
        val b = snap(toMinutes)
        val start = minOf(a, b).coerceIn(0, DAY_MINUTES - STEP_MINUTES)
        val length = kotlin.math.abs(b - a).coerceIn(STEP_MINUTES, DAY_MINUTES - start)
        return start to length
    }

    /** A position in the grid, in minutes from midnight, snapped to the quarter hour it draws. */
    fun snap(rawMinutes: Float): Int =
        (Math.round(rawMinutes / STEP_MINUTES) * STEP_MINUTES).toInt().coerceIn(0, DAY_MINUTES)

    private const val DAY_MINUTES = 24 * 60

    /** Resizing never goes below one step, and never runs past midnight. */
    fun resizedDuration(start: LocalDateTime, currentMinutes: Int, deltaMinutes: Int): Int {
        val midnight = start.toLocalDate().atStartOfDay().plusDays(1)
        val longest = Duration.between(start, midnight).toMinutes().toInt()
        return (currentMinutes + deltaMinutes).coerceIn(STEP_MINUTES, longest.coerceAtLeast(STEP_MINUTES))
    }
}
