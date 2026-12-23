package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarMathTest {

    @Test
    fun gridAlwaysCoversWholeWeeks() {
        var month = YearMonth.of(2025, 1)
        repeat(24) {
            val grid = CalendarMath.monthGrid(month, DayOfWeek.SATURDAY)
            assertEquals(0, grid.size % 7)
            assertTrue(grid.contains(month.atDay(1)))
            assertTrue(grid.contains(month.atEndOfMonth()))
            assertEquals(month.atDay(1).dayOfWeek, grid.first { it == month.atDay(1) }.dayOfWeek)
            month = month.plusMonths(1)
        }
    }

    @Test
    fun leadingBlanksRespectFirstDayOfWeek() {
        val month = YearMonth.of(2025, 6) // 1 June 2025 is a Sunday
        assertEquals(1, CalendarMath.leadingBlanks(month, DayOfWeek.SATURDAY))
        assertEquals(0, CalendarMath.leadingBlanks(month, DayOfWeek.SUNDAY))
        assertEquals(6, CalendarMath.leadingBlanks(month, DayOfWeek.MONDAY))
    }

    @Test
    fun february2025StartingOnSaturdayFitsInFourWeeks() {
        val month = YearMonth.of(2025, 2) // 1 February 2025 is a Saturday, 28 days
        assertEquals(4, CalendarMath.weekCount(month, DayOfWeek.SATURDAY))
    }

    @Test
    fun weekdayOrderStartsAtTheChosenDay() {
        val order = CalendarMath.weekdayOrder(DayOfWeek.SATURDAY)
        assertEquals(7, order.size)
        assertEquals(DayOfWeek.SATURDAY, order.first())
        assertEquals(DayOfWeek.FRIDAY, order.last())
        assertEquals(DayOfWeek.SUNDAY, CalendarMath.weekdayOrder(DayOfWeek.SUNDAY).first())
    }

    @Test
    fun monthStartingOnFirstDayOfWeekHasNoLeadingBlanks() {
        val month = YearMonth.from(LocalDate.of(2025, 11, 1)) // Saturday
        assertEquals(0, CalendarMath.leadingBlanks(month, DayOfWeek.SATURDAY))
    }
}
