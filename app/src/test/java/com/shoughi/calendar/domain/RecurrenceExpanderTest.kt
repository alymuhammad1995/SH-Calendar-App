package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RecurrenceExpanderTest {

    private val start = LocalDateTime.of(2026, 12, 16, 17, 0)

    @Test
    fun aOneOffEventOccursOnlyOnItsOwnDay() {
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.NONE, emptySet(), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)
        ).map { it.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 12, 16)), days)
    }

    @Test
    fun dailyRepeatsEveryDayInTheRange() {
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.DAILY, emptySet(), LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19)),
            days
        )
    }

    @Test
    fun weeklyKeepsTheSameWeekday() {
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.WEEKLY, emptySet(), LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 31)
        ).map { it.toLocalDate() }
        assertEquals(7, days.size)
        assertTrue(days.all { it.dayOfWeek == start.dayOfWeek })
    }

    @Test
    fun monthlyClampsToTheShortMonth() {
        val endOfJanuary = LocalDateTime.of(2026, 1, 31, 9, 0)
        val days = RecurrenceExpander.occurrences(
            endOfJanuary, Recurrence.MONTHLY, emptySet(), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 4, 30)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 30)),
            days
        )
    }

    @Test
    fun yearlyKeepsTheDayAndMonth() {
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.YEARLY, emptySet(), LocalDate.of(2026, 1, 1), LocalDate.of(2029, 12, 31)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(LocalDate.of(2026, 12, 16), LocalDate.of(2027, 12, 16), LocalDate.of(2028, 12, 16), LocalDate.of(2029, 12, 16)),
            days
        )
    }

    @Test
    fun anExceptionRemovesExactlyOneOccurrence() {
        val skipped = setOf(LocalDate.of(2026, 12, 17))
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.DAILY, skipped, LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 18)
        ).map { it.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 18)), days)
    }

    @Test
    fun everyOccurrenceKeepsTheOriginalTimeOfDay() {
        val times = RecurrenceExpander.occurrences(
            start, Recurrence.DAILY, emptySet(), LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 20)
        )
        assertTrue(times.all { it.hour == 17 && it.minute == 0 })
    }
}

class SeriesSplitTest {

    @Test
    fun anEndDateStopsTheSeries() {
        val start = LocalDateTime.of(2026, 12, 16, 17, 0)
        val days = RecurrenceExpander.occurrences(
            start, Recurrence.DAILY, emptySet(),
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31),
            until = LocalDate.of(2026, 12, 18)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 18)),
            days
        )
    }
}
