package com.shoughi.calendar.domain

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Jumping to a month: the picker speaks the app's calendar, and a Hijri choice has to become the
 * Gregorian month its first day falls in, because that is what the grid is built from.
 */
class DateJumpTest {

    @Test
    fun aHijriMonthBecomesTheGregorianMonthItBeginsIn() {
        // 1 Ramadan 1447 is in February 2026.
        val month = DateJump.gregorianMonthFor(1447, 9)
        val first = HijriConverter.toGregorian(HijriDate(1447, 9, 1))
        assertEquals(YearMonth.from(first), month)
    }

    @Test
    fun theAdjustmentShiftsTheMonthTheSameWayTheAppDoes() {
        val plain = DateJump.gregorianMonthFor(1447, 9, adjustment = 0)
        val shifted = HijriConverter.toGregorian(HijriDate(1447, 9, 1), adjustmentDays = 2)
        assertEquals(YearMonth.from(shifted), DateJump.gregorianMonthFor(1447, 9, adjustment = 2))
        assertTrue(!plain.isAfter(YearMonth.from(shifted)))
    }

    @Test
    fun aGregorianMonthHasAHijriMonthForItsHeader() {
        val hijri = DateJump.hijriMonthFor(YearMonth.of(2026, 12))
        val expected = HijriConverter.fromGregorian(java.time.LocalDate.of(2026, 12, 1))
        assertEquals(expected.year, hijri.year)
        assertEquals(expected.month, hijri.month)
        assertEquals(1, hijri.day)
    }

    @Test
    fun theYearsOfferedReachBothWays() {
        val years = DateJump.yearsAround(1447, span = 10)
        assertEquals(1437, years.first)
        assertEquals(1457, years.last)
    }
}
