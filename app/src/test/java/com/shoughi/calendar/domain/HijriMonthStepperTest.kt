package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The arrows step months of whichever calendar is primary. With Hijri primary that means the year
 * rolls at Muharram and Dhu al-Hijjah, and a 29 day month is followed by a 30 day one rather than by
 * a fixed number of Gregorian days.
 */
class HijriMonthStepperTest {

    @Test
    fun forwardFromDhuAlHijjahRollsIntoTheNewYear() {
        assertEquals(HijriDate(1449, 1, 1), HijriMonthStepper.step(HijriDate(1448, 12, 1), 1))
    }

    @Test
    fun backFromMuharramRollsIntoTheOldYear() {
        assertEquals(HijriDate(1447, 12, 1), HijriMonthStepper.step(HijriDate(1448, 1, 1), -1))
    }

    @Test
    fun aTwentyNineDayMonthIsFollowedByTheNextHijriMonth() {
        val (year, month) = (1..12).map { 1448 to it }
            .first { (y, m) -> HijriConverter.monthLength(y, m) == 29 }
        val next = HijriMonthStepper.step(HijriDate(year, month, 1), 1)
        val lastOfShort = HijriConverter.toGregorian(HijriDate(year, month, 29))
        val firstOfNext = HijriConverter.toGregorian(HijriDate(next.year, next.month, 1))
        assertEquals("the next month starts the day after the 29th", lastOfShort.plusDays(1), firstOfNext)
        assertEquals(next.month, HijriConverter.fromGregorian(lastOfShort.plusDays(1)).month)
    }

    @Test
    fun steppingForwardAndBackReturnsToTheSameMonth() {
        val start = HijriDate(1448, 9, 1)
        assertEquals(start, HijriMonthStepper.step(HijriMonthStepper.step(start, 1), -1))
    }
}
