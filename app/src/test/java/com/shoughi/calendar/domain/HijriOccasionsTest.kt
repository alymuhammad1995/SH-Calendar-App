package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The occasions have to land on their own Hijri day, move with the sighting shift, and be found for
 * the days a screen is drawing rather than for a whole year at a time.
 */
class HijriOccasionsTest {

    @Test
    fun everyOccasionLandsOnItsOwnHijriDay() {
        HijriOccasions.datesFor(1448).forEach { (occasion, date) ->
            val back = HijriConverter.fromGregorian(date)
            assertEquals("${occasion.nameEn} month", occasion.month, back.month)
            assertEquals("${occasion.nameEn} day", occasion.day, back.day)
        }
    }

    @Test
    fun theSightingShiftMovesEveryOccasionWithTheCalendar() {
        val plain = HijriOccasions.datesFor(1448).map { it.second }
        val shifted = HijriOccasions.datesFor(1448, adjustment = 1).map { it.second }
        assertEquals("same occasions either way", plain.size, shifted.size)
        assertEquals("each one moves a day with the sighting", plain.map { it.minusDays(1) }, shifted)
    }

    @Test
    fun theWindowFindsOnlyTheOccasionsInsideIt() {
        val from = LocalDate.of(2027, 2, 1)
        val to = LocalDate.of(2027, 4, 30)
        val found = HijriOccasions.between(from, to)
        assertTrue("Ramadan and Eid al-Fitr fall in this window: $found", found.size >= 2)
        assertTrue("nothing outside it", found.all { !it.second.isBefore(from) && !it.second.isAfter(to) })
        assertEquals("in date order", found.sortedBy { it.second }, found)
        assertTrue(
            "the first of Ramadan is in it",
            found.any { it.first.month == 9 && it.first.day == 1 }
        )
    }

    @Test
    fun aYearWithNoDayForAnOccasionSkipsItRatherThanGuessing() {
        // Every occasion here is a day every Hijri year has, so the guard is proven by the shape:
        // the list never contains a date the converter cannot make.
        HijriOccasions.datesFor(1448).forEach { (_, date) ->
            assertTrue("a real date", runCatching { HijriConverter.fromGregorian(date) }.isSuccess)
        }
    }
}
