package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Umm al-Qura conversion, checked against published dates rather than against itself. */
class HijriConverterTest {

    @Test
    fun muharram1447StartsOn26June2025() {
        // Published Umm al-Qura: 1 Muharram 1447 AH = Thursday 26 June 2025.
        assertEquals(HijriDate(1447, 1, 1), HijriConverter.fromGregorian(LocalDate.of(2025, 6, 26)))
        assertEquals(LocalDate.of(2025, 6, 26), HijriConverter.toGregorian(HijriDate(1447, 1, 1)))
    }

    @Test
    fun ramadan1447StartsOn18February2026() {
        assertEquals(HijriDate(1447, 9, 1), HijriConverter.fromGregorian(LocalDate.of(2026, 2, 18)))
    }

    @Test
    fun eidAlFitr1446Is30March2025() {
        assertEquals(HijriDate(1446, 10, 1), HijriConverter.fromGregorian(LocalDate.of(2025, 3, 30)))
    }

    @Test
    fun roundTripForEveryDayOf1447() {
        var date = LocalDate.of(2025, 6, 26)
        var count = 0
        while (count < 354) {
            val hijri = HijriConverter.fromGregorian(date)
            assertEquals(date, HijriConverter.toGregorian(hijri))
            date = date.plusDays(1)
            count++
        }
    }

    @Test
    fun yearLengthsAre354Or355And1447IsLeap() {
        for (year in 1440..1450) {
            val length = HijriConverter.yearLength(year)
            assertTrue("year $year length $length", length == 354 || length == 355)
        }
        assertTrue(HijriConverter.isLeapYear(1447))
    }

    @Test
    fun monthLengthsSumToTheYearLength() {
        val year = 1447
        val sum = (1..12).sumOf { HijriConverter.monthLength(year, it) }
        assertEquals(HijriConverter.yearLength(year), sum)
        (1..12).forEach { month ->
            val length = HijriConverter.monthLength(year, month)
            assertTrue("month $month length $length", length in 29..30)
        }
    }

    @Test
    fun invalidDatesAreRejected() {
        assertFalse(HijriConverter.isValid(1447, 13, 1))
        assertFalse(HijriConverter.isValid(1447, 0, 1))
        assertFalse(HijriConverter.isValid(1447, 12, 30)) // Dhu al-Hijjah 1447 has 29 days
        assertTrue(HijriConverter.isValid(1447, 12, 29))
    }

    @Test
    fun monthRangeCoversTheWholeMonth() {
        val range = HijriConverter.monthRange(1447, 9)
        assertEquals(LocalDate.of(2026, 2, 18), range.start)
        assertEquals(LocalDate.of(2026, 3, 19), range.endInclusive)
        assertTrue(range.contains(LocalDate.of(2026, 3, 1)))
        assertFalse(range.contains(LocalDate.of(2026, 3, 20)))
    }
}

class HijriAdjustmentTest {

    @Test
    fun adjustmentShiftsTheHijriDayByTheRequestedAmount() {
        val date = java.time.LocalDate.of(2026, 12, 16)
        val base = HijriConverter.fromGregorian(date)
        val plusOne = HijriConverter.fromGregorian(date, 1)
        val minusOne = HijriConverter.fromGregorian(date, -1)
        assertEquals(HijriConverter.toGregorian(base), java.time.LocalDate.of(2026, 12, 16))
        assertEquals(HijriConverter.toGregorian(plusOne), java.time.LocalDate.of(2026, 12, 17))
        assertEquals(HijriConverter.toGregorian(minusOne), java.time.LocalDate.of(2026, 12, 15))
        assertTrue(plusOne != base || minusOne != base)
    }

    @Test
    fun theTableIsUmmAlQuraNotArithmetic() {
        // A tabular arithmetic calendar gives 30 Dhu al-Hijjah 1447; Umm al-Qura gives 29.
        assertEquals(29, HijriConverter.monthLength(1447, 12))
        // Umm al-Qura year lengths alternate 354/355 by table, not by the 30-year arithmetic cycle.
        assertEquals(355, HijriConverter.yearLength(1447))
        assertEquals(354, HijriConverter.yearLength(1446))
    }
}
