package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A week-long event in a grid of days: it belongs to every day it covers, and each day says whether
 * the bar carries on, so the second of five days does not read as a one-day event.
 */
class MonthSpansTest {

    private val start = LocalDate.of(2026, 12, 21)
    private val last = LocalDate.of(2026, 12, 27)

    @Test
    fun aDayOutsideTheSpanIsNotCovered() {
        assertNull(MonthSpans.position(start, last, LocalDate.of(2026, 12, 20)))
        assertNull(MonthSpans.position(start, last, LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun theFirstDayOpensTheBar() {
        val position = MonthSpans.position(start, last, start)!!
        assertFalse(position.continuesBefore)
        assertTrue(position.continuesAfter)
        assertTrue(position.firstDay)
    }

    @Test
    fun aDayInTheMiddleCarriesOnBothWays() {
        val position = MonthSpans.position(start, last, LocalDate.of(2026, 12, 24))!!
        assertTrue(position.continuesBefore)
        assertTrue(position.continuesAfter)
        assertFalse(position.firstDay)
        assertFalse(position.lastDay)
    }

    @Test
    fun theLastDayClosesTheBar() {
        val position = MonthSpans.position(start, last, last)!!
        assertTrue(position.continuesBefore)
        assertFalse(position.continuesAfter)
        assertTrue(position.lastDay)
    }

    @Test
    fun aOneDayEventHasNoMarkers() {
        val day = LocalDate.of(2026, 12, 24)
        val position = MonthSpans.position(day, day, day)!!
        assertEquals("اجتماع", MonthSpans.label("اجتماع", position))
    }

    @Test
    fun theLabelSaysWhichEndsCarryOn() {
        assertEquals("رحلة ›", MonthSpans.label("رحلة", MonthSpans.position(start, last, start)))
        assertEquals("‹ رحلة ›", MonthSpans.label("رحلة", MonthSpans.position(start, last, LocalDate.of(2026, 12, 24))))
        assertEquals("‹ رحلة", MonthSpans.label("رحلة", MonthSpans.position(start, last, last)))
    }

    @Test
    fun aWholeDayEventOfFiveDaysEndsFourDaysLater() {
        assertEquals(LocalDate.of(2026, 12, 25), MonthSpans.lastDay(start, 5 * 1440, allDay = true))
        assertEquals(start, MonthSpans.lastDay(start, 5 * 1440, allDay = false))
        assertEquals(start, MonthSpans.lastDay(start, 1440, allDay = true))
    }
}
