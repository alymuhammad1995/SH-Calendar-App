package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The three shapes a birthday is stored in on a phone, and the one the calendar can draw.
 *
 * A birthday with no year still has to land somewhere, so it lands on a leap year: the twenty-ninth
 * of February keeps its day instead of being pushed into March.
 */
class BirthdaysTest {

    @Test
    fun aFullDateIsReadAsItIs() {
        assertEquals(LocalDate.of(1995, 5, 2), Birthdays.parse("1995-05-02"))
    }

    @Test
    fun aDayAndMonthWithNoYearLandsOnALeapYear() {
        assertEquals(LocalDate.of(2000, 12, 25), Birthdays.parse("--12-25"))
        assertEquals(LocalDate.of(2000, 5, 2), Birthdays.parse("05-02"))
    }

    @Test
    fun theTwentyNinthOfFebruarySurvives() {
        assertEquals(LocalDate.of(2000, 2, 29), Birthdays.parse("--02-29"))
    }

    @Test
    fun aTimestampIsReadByItsDate() {
        assertEquals(LocalDate.of(1990, 3, 14), Birthdays.parse("1990-03-14T00:00:00.000Z"))
    }

    @Test
    fun anEmptyOrBrokenValueIsNoBirthday() {
        assertNull(Birthdays.parse(null))
        assertNull(Birthdays.parse(""))
        assertNull(Birthdays.parse("غدًا"))
        assertNull(Birthdays.parse("2026-13-40"))
    }

    @Test
    fun theEventIsCalledByThePersonsName() {
        assertEquals("أحمد", Birthdays.title("  أحمد  "))
    }
}
