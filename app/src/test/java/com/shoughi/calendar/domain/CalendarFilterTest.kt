package com.shoughi.calendar.domain

import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Hiding a calendar hides its events; nothing is deleted and nothing unexplained is shown. */
class CalendarFilterTest {

    private val at = LocalDateTime.of(2026, 12, 18, 9, 0)
    private val events = listOf(
        CalendarEvent(1, "شغل", at, 60, calendarId = 1),
        CalendarEvent(2, "بيت", at, 60, calendarId = 2)
    )
    private val both = listOf(
        CalendarInfo(1, "شغل", CalendarPalette.colors[0], visible = true),
        CalendarInfo(2, "بيت", CalendarPalette.colors[1], visible = true)
    )

    @Test
    fun bothCalendarsShowEverythingWhenTheyAreBothOn() {
        assertEquals(2, CalendarFilter.visibleEvents(events, both).size)
    }

    @Test
    fun hidingOneCalendarHidesOnlyItsEvents() {
        val hidden = listOf(both[0], both[1].copy(visible = false))
        val visible = CalendarFilter.visibleEvents(events, hidden)
        assertEquals(listOf(1L), visible.map { it.id })
    }

    @Test
    fun anEventWhoseCalendarIsGoneIsNotShown() {
        val onlyOne = listOf(both[0])
        assertEquals(listOf(1L), CalendarFilter.visibleEvents(events, onlyOne).map { it.id })
    }

    @Test
    fun everyCalendarHasItsOwnColour() {
        val visible = CalendarFilter.visibleEvents(events, both)
        val colours = visible.map { CalendarFilter.colorOf(it.calendarId, both) }
        assertEquals(CalendarPalette.colors[0], colours[0])
        assertEquals(CalendarPalette.colors[1], colours[1])
    }

    @Test
    fun anUnknownCalendarFallsBackToTheDefaultColour() {
        assertEquals(CalendarPalette.DEFAULT_COLOR_ARGB, CalendarFilter.colorOf(99, both))
    }

    @Test
    fun aNewCalendarTakesTheNextColour() {
        assertEquals(CalendarPalette.colors[2], CalendarPalette.colorFor(2))
        assertTrue(CalendarPalette.colorFor(CalendarPalette.colors.size) == CalendarPalette.colors[0])
    }
}
