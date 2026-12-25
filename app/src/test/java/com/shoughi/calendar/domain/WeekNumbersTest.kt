package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The number in the month's margin. It is the ISO week of the day the row starts on, so a number
 * read off this app means the same thing as the number in any other calendar.
 */
class WeekNumbersTest {

    @Test
    fun theFourthOfJanuaryIsAlwaysInTheFirstWeek() {
        assertEquals(1, WeekNumbers.iso(LocalDate.of(2026, 1, 4)))
        assertEquals(1, WeekNumbers.iso(LocalDate.of(2027, 1, 4)))
    }

    @Test
    fun aMondayBelongsToTheWeekItStarts() {
        // 29 December 2025 is a Monday, and it belongs to the first week of 2026.
        assertEquals(1, WeekNumbers.iso(LocalDate.of(2025, 12, 29)))
    }

    @Test
    fun aSaturdayRowCarriesItsOwnWeeksNumber() {
        val row = (0..6).map { LocalDate.of(2026, 3, 7).plusDays(it.toLong()) }
        assertEquals(WeekNumbers.iso(LocalDate.of(2026, 3, 7)), WeekNumbers.forRow(row))
    }

    @Test
    fun consecutiveRowsAreOneWeekApart() {
        val first = WeekNumbers.iso(LocalDate.of(2026, 3, 7))
        val second = WeekNumbers.iso(LocalDate.of(2026, 3, 14))
        assertEquals(first + 1, second)
    }

    @Test
    fun anEmptyRowHasNoNumber() {
        assertNull(WeekNumbers.forRow(emptyList()))
    }
}
