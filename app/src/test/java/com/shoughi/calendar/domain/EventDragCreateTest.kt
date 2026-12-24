package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Drawing an event on empty space: the two ends of the drag, snapped to the quarter hour the grid
 * draws, become a start and a length.
 */
class EventDragCreateTest {

    @Test
    fun aDragDownwardBecomesAStartAndALength() {
        // 09:02 to 10:05: two minutes past nine is nine, five past ten is ten, so it runs an hour.
        val (start, length) = EventDrag.createdRange(9 * 60 + 2f, 10 * 60 + 5f)
        assertEquals(9 * 60, start)
        assertEquals(60, length)

        // And 09:08 to 10:07 rounds out to a quarter past nine and back to ten: forty-five minutes.
        val (laterStart, laterLength) = EventDrag.createdRange(9 * 60 + 8f, 10 * 60 + 7f)
        assertEquals(9 * 60 + 15, laterStart)
        assertEquals(45, laterLength)
    }

    @Test
    fun aDragUpwardStillStartsAtTheTop() {
        val (start, length) = EventDrag.createdRange(11 * 60 + 1f, 9 * 60 + 59f)
        assertEquals(10 * 60, start)
        assertEquals(60, length)
    }

    @Test
    fun aTapLikeDragIsStillOneStepLong() {
        val (start, length) = EventDrag.createdRange(8 * 60 + 3f, 8 * 60 + 4f)
        assertEquals(8 * 60, start)
        assertEquals(EventDrag.STEP_MINUTES, length)
    }

    @Test
    fun aDragPastMidnightStopsAtTheEndOfTheDay() {
        val (start, length) = EventDrag.createdRange(23 * 60 + 10f, 26 * 60f)
        assertEquals(23 * 60 + 15, start)
        assertEquals(45, length)
    }

    @Test
    fun theDrawnRangeOpensTheEditorAtThatTime() {
        val (start, length) = EventDrag.createdRange(13 * 60 + 28f, 14 * 60 + 2f)
        val day = LocalDate.of(2026, 12, 24)
        val begin = LocalDateTime.of(day, java.time.LocalTime.MIDNIGHT).plusMinutes(start.toLong())
        assertEquals(LocalDateTime.of(2026, 12, 24, 13, 30), begin)
        assertEquals(30, length)
    }
}
