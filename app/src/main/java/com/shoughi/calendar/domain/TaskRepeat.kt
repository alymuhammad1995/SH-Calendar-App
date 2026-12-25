package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * A task that comes back. Ticking it off does not end it: it moves to its next day, because "water
 * the plants" finished today is "water the plants" again in three days.
 *
 * The next day is always in the future. A daily task left unticked for a week lands on tomorrow
 * rather than on six days already gone, which is the only reading that leaves the list useful.
 */
object TaskRepeat {

    /** The rule a task repeats on, or null for a task that happens once. */
    fun next(due: LocalDate, recurrence: Recurrence, interval: Int, today: LocalDate): LocalDate {
        if (recurrence == Recurrence.NONE) return due
        val step = interval.coerceAtLeast(1)
        var candidate = advance(due, recurrence, step)
        var guard = 0
        while (!candidate.isAfter(today) && guard < 5000) {
            candidate = advance(candidate, recurrence, step)
            guard++
        }
        return candidate
    }

    private fun advance(from: LocalDate, recurrence: Recurrence, step: Int): LocalDate = when (recurrence) {
        Recurrence.DAILY -> from.plusDays(step.toLong())
        Recurrence.WEEKLY -> from.plusWeeks(step.toLong())
        Recurrence.MONTHLY -> {
            val target = YearMonth.from(from).plusMonths(step.toLong())
            target.atDay(minOf(from.dayOfMonth, target.lengthOfMonth()))
        }
        Recurrence.YEARLY -> {
            val target = YearMonth.from(from).plusYears(step.toLong())
            target.atDay(minOf(from.dayOfMonth, target.lengthOfMonth()))
        }
        // A task has no weekday-of-the-month rule of its own; anything unexpected behaves as daily.
        else -> from.plusDays(step.toLong())
    }
}
