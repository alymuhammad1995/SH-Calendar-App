package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/** Dragging an event moves it by quarter hours and never off its own day. */
class EventDragTest {

    private val hourRow = 52f

    @Test
    fun aDragIsMeasuredInQuarterHours() {
        assertEquals(60, EventDrag.minutesFor(52f, hourRow))
        assertEquals(30, EventDrag.minutesFor(26f, hourRow))
        assertEquals(15, EventDrag.minutesFor(13f, hourRow))
    }

    @Test
    fun aSmallWobbleDoesNotMoveTheEvent() {
        assertEquals(0, EventDrag.minutesFor(3f, hourRow))
        assertEquals(0, EventDrag.minutesFor(-3f, hourRow))
    }

    @Test
    fun aDragUpwardMovesTheEventEarlier() {
        assertEquals(-60, EventDrag.minutesFor(-52f, hourRow))
    }

    @Test
    fun movingKeepsTheEventOnItsOwnDay() {
        val start = LocalDateTime.of(2026, 12, 18, 9, 0)
        assertEquals(LocalDateTime.of(2026, 12, 18, 10, 0), EventDrag.movedStart(start, 60))
        assertEquals(LocalDateTime.of(2026, 12, 18, 8, 0), EventDrag.movedStart(start, -60))
        assertEquals(LocalDateTime.of(2026, 12, 18, 23, 45), EventDrag.movedStart(start, 24 * 60))
        assertEquals(LocalDateTime.of(2026, 12, 18, 0, 0), EventDrag.movedStart(start, -24 * 60))
    }

    @Test
    fun resizingNeverGoesBelowOneStep() {
        val start = LocalDateTime.of(2026, 12, 18, 9, 0)
        assertEquals(15, EventDrag.resizedDuration(start, 30, -60))
        assertEquals(60, EventDrag.resizedDuration(start, 30, 30))
    }

    @Test
    fun resizingStopsAtMidnight() {
        val start = LocalDateTime.of(2026, 12, 18, 23, 0)
        assertEquals(60, EventDrag.resizedDuration(start, 45, 60))
    }
}
