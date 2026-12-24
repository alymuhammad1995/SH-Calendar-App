package com.shoughi.calendar.domain

import java.time.LocalDate

/**
 * An event that runs over several days, seen one day at a time.
 *
 * The month grid is a grid of days, so a week-long trip cannot be one unbroken bar in it without
 * painting over the lines that make it a grid. What it can do is say, on each day it covers, that
 * this is the same event and that it carries on: the first day opens the bar, the last closes it,
 * and the days between are marked at both ends.
 */
object MonthSpans {

    /**
     * The last day an event covers: its own day, unless it is a whole-day event of several days.
     * A timed event that runs past midnight still belongs to the day it started on, which is how the
     * rest of the app draws it.
     */
    fun lastDay(start: LocalDate, durationMinutes: Int, allDay: Boolean): LocalDate =
        if (allDay) start.plusDays((durationMinutes / 1440L - 1).coerceAtLeast(0)) else start

    /** Where a span sits on a day: null when the event does not cover that day at all. */
    fun position(start: LocalDate, lastDay: LocalDate, date: LocalDate): Position? {
        if (date.isBefore(start) || date.isAfter(lastDay)) return null
        return Position(
            continuesBefore = date.isAfter(start),
            continuesAfter = date.isBefore(lastDay),
            firstDay = date == start,
            lastDay = date == lastDay
        )
    }

    data class Position(
        val continuesBefore: Boolean,
        val continuesAfter: Boolean,
        val firstDay: Boolean,
        val lastDay: Boolean
    )

    /**
     * The title as a day cell shows it. A bar that carries on says so at the end it carries on
     * from, so "رحلة" on the second of five days does not read as a one-day event with a wrong name.
     */
    fun label(title: String, position: Position?): String {
        if (position == null) return title
        val open = if (position.continuesBefore) "‹ " else ""
        val close = if (position.continuesAfter) " ›" else ""
        return open + title + close
    }
}
