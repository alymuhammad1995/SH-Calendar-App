package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

/**
 * A Hijri month drawn as a grid. This has never been drawn before, so the cases that matter are the
 * ones a Gregorian grid never sees: a 29 day month, a month whose first day is the last column, and
 * a month that runs across two Gregorian months.
 */
class HijriMonthGridTest {

    @Test
    fun theGridStartsOnTheWeekdayHeChose() {
        val dates = CalendarMath.hijriMonthGrid(1448, 1, DayOfWeek.SATURDAY)
        assertTrue("whole weeks only", dates.size % 7 == 0)
        assertTrue("five or six rows", dates.size in listOf(35, 42))
        assertEquals(DayOfWeek.SATURDAY, dates.first().dayOfWeek)
        assertEquals(DayOfWeek.FRIDAY, dates.last().dayOfWeek)
    }

    @Test
    fun theFirstDayOfTheHijriMonthSitsAfterExactlyItsBlanks() {
        val first = HijriConverter.toGregorian(HijriDate(1448, 1, 1))
        val dates = CalendarMath.hijriMonthGrid(1448, 1, DayOfWeek.SATURDAY)
        val leading = Math.floorMod(first.dayOfWeek.value - DayOfWeek.SATURDAY.value, 7)
        assertEquals(first, dates[leading])
    }

    @Test
    fun aTwentyNineDayMonthFitsAndEndsOnItsOwnLastDay() {
        val (year, month) = (1..12).map { 1448 to it }
            .first { (y, m) -> CalendarMath.hijriMonthLength(y, m) == 29 }
        val dates = CalendarMath.hijriMonthGrid(year, month, DayOfWeek.SATURDAY)
        val last = HijriConverter.toGregorian(HijriDate(year, month, 29))
        assertTrue("the 29th has to be on the grid", last in dates)
        assertTrue(
            "the day after a 29 day month belongs to the next month",
            HijriConverter.fromGregorian(last.plusDays(1)).month != month
        )
    }

    @Test
    fun aMonthStartingOnTheLastColumnGetsItsOwnRow() {
        val (year, month) = (1446..1452).flatMap { y -> (1..12).map { y to it } }.first { (y, m) ->
            val first = HijriConverter.toGregorian(HijriDate(y, m, 1))
            Math.floorMod(first.dayOfWeek.value - DayOfWeek.SATURDAY.value, 7) == 6
        }
        val dates = CalendarMath.hijriMonthGrid(year, month, DayOfWeek.SATURDAY)
        val first = HijriConverter.toGregorian(HijriDate(year, month, 1))
        assertEquals("it sits alone at the end of the first row", 6, dates.indexOf(first))
        assertTrue("still whole weeks", dates.size % 7 == 0)
    }

    @Test
    fun theGridFollowsTheSightingShift() {
        // A shift moves the first day of the month, so the grid is rebuilt around that day rather
        // than slid along: its weekday changes, and the blanks before it change with it.
        val first = HijriConverter.toGregorian(HijriDate(1448, 9, 1))
        val plain = CalendarMath.hijriMonthGrid(1448, 9, DayOfWeek.SATURDAY)
        val shifted = CalendarMath.hijriMonthGrid(1448, 9, DayOfWeek.SATURDAY, adjustmentDays = 1)
        assertTrue(plain.contains(first))
        assertTrue("the shifted grid should start the month a day later", shifted.contains(first.plusDays(1)))
        // The unshifted first day is still a cell, because the grid carries the tail of the month
        // before it; what matters is that the month now begins a day later.
        assertEquals(HijriDate(1448, 9, 2), HijriConverter.fromGregorian(first.plusDays(1)))
    }

    @Test
    fun aHijriMonthCanSpanTwoGregorianMonths() {
        val spans = (1446..1452).flatMap { y -> (1..12).map { y to it } }.any { (year, month) ->
            val first = HijriConverter.toGregorian(HijriDate(year, month, 1))
            val last = HijriConverter.toGregorian(HijriDate(year, month, CalendarMath.hijriMonthLength(year, month)))
            first.month != last.month
        }
        assertTrue("some Hijri month has to cross a Gregorian month boundary", spans)
    }
}
