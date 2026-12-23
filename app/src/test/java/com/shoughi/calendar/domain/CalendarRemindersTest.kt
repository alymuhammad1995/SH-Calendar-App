package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** A calendar's default reminder: the order it is walked in, and how it reads. */
class CalendarRemindersTest {

    @Test
    fun theOffsetsStartAtNoneAndWalkForward() {
        assertEquals(null, CalendarReminders.OFFSETS.first())
        assertEquals(10, CalendarReminders.OFFSETS[3])
    }

    @Test
    fun cyclingWalksTheWholeListAndComesBack() {
        var current: Int? = null
        val seen = mutableListOf<Int?>()
        repeat(CalendarReminders.OFFSETS.size) {
            seen.add(current)
            current = CalendarReminders.next(current)
        }
        assertEquals(CalendarReminders.OFFSETS, seen)
        assertEquals("after the last it starts again", null, current)
    }

    @Test
    fun anUnknownValueStartsFromTheBeginning() {
        assertEquals(CalendarReminders.OFFSETS.first(), CalendarReminders.next(7))
    }

    // How a reminder reads is a string-table question now: the switcher uses the same chip label
    // as the quick-add sheet, and ReminderChipStringsTest holds both languages to it.
}
