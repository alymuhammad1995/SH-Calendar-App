package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Whole-day events: how a sentence makes one, and how the views keep them out of the hour grid. */
class AllDayTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun parse(text: String) = QuickAddParser.parse(text, today, LocalTime.of(9, 0))

    @Test
    fun aWholeDayIsReadFromTheSentence() {
        val event = parse("بكرة كل اليوم مؤتمر")!!
        assertTrue("it should be a whole-day event", event.allDay)
        assertEquals(LocalDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT), event.start)
        assertEquals(1440, event.durationMinutes)
        assertEquals("مؤتمر", event.title)
    }

    @Test
    fun theOtherWaysOfSayingItWorkToo() {
        listOf("طوال اليوم سفر", "طول اليوم سفر", "اليوم كله سفر").forEach { sentence ->
            val event = parse(sentence)!!
            assertTrue("$sentence should be a whole-day event", event.allDay)
            assertEquals("سفر", event.title)
        }
    }

    @Test
    fun anOrdinarySentenceIsStillTimed() {
        val event = parse("بكرة ٩ الصبح تمرين")!!
        assertFalse(event.allDay)
        assertEquals(60, event.durationMinutes)
        assertEquals(LocalTime.of(9, 0), event.start.toLocalTime())
    }

    @Test
    fun aWholeDayEventIsNotDrawnOnTheHourGrid() {
        val allDay = EventRef(1, "مؤتمر", LocalDateTime.of(today, LocalTime.MIDNIGHT), 1440, allDay = true)
        val timed = EventRef(2, "تمرين", LocalDateTime.of(today, LocalTime.of(9, 0)), 60)
        assertTrue("the timed event belongs on the grid", EventLayout.forDay(listOf(allDay, timed), today).any { it.id == 2L })
        assertFalse("the whole-day event does not", EventLayout.forDay(listOf(allDay, timed), today).any { it.id == 1L })
    }

    @Test
    fun aMultiDayEventCoversEachOfItsDays() {
        val trip = EventRef(3, "سفر", LocalDateTime.of(today, LocalTime.MIDNIGHT), 1440 * 3, allDay = true)
        assertEquals(today.plusDays(2), trip.lastDay)
        assertTrue(trip.covers(today))
        assertTrue(trip.covers(today.plusDays(1)))
        assertTrue(trip.covers(today.plusDays(2)))
        assertFalse(trip.covers(today.plusDays(3)))
        assertFalse(trip.covers(today.minusDays(1)))
        assertEquals(1, EventLayout.allDayFor(listOf(trip), today.plusDays(1)).size)
        assertEquals(0, EventLayout.allDayFor(listOf(trip), today.plusDays(3)).size)
    }

    @Test
    fun aDayWithOnlyWholeDayEventsHasNothingTimed() {
        val allDay = EventRef(1, "مؤتمر", LocalDateTime.of(today, LocalTime.MIDNIGHT), 1440, allDay = true)
        assertFalse(EventLayout.hasTimed(listOf(allDay), today))
    }
}
