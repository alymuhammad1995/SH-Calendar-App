package com.shoughi.calendar.domain

import java.time.LocalDateTime

/**
 * When to set off, and the few lengths a person actually picks.
 *
 * The travel time is his own number, not a route: the app does not ask a map server and does not
 * need to, because what he wants from it is one sentence — "leave at eight" — and he knows the road
 * better than any server does.
 */
object TravelTime {

    /** A quarter of an hour at a time, up to two hours, with "none" first. */
    val STEPS: List<Int> = listOf(0, 15, 30, 45, 60, 90, 120)

    /** The next step after this one, wrapping back to none. */
    fun next(current: Int): Int {
        val index = STEPS.indexOf(current)
        return if (index < 0) STEPS.first() else STEPS[(index + 1) % STEPS.size]
    }

    /** The moment he has to leave, or null when there is no travel time to work from. */
    fun leaveAt(start: LocalDateTime, minutes: Int): LocalDateTime? =
        if (minutes <= 0) null else start.minusMinutes(minutes.toLong())
}
