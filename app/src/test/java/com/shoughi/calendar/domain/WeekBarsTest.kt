package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A week of columns, and the whole-day events that run across them.
 *
 * A trip from Tuesday to Thursday is one bar covering three columns, not three chips; a bar that
 * began before the week runs to the edge; and two bars that would sit on top of each other move
 * down a lane instead.
 */
class WeekBarsTest {

    private val days = (0..6).map { LocalDate.of(2026, 12, 20).plusDays(it.toLong()) }

    private fun allDay(title: String, start: LocalDate, lastDay: LocalDate, id: Long = 1) = EventRef(
        id = id,
        title = title,
        start = LocalDateTime.of(start, java.time.LocalTime.MIDNIGHT),
        // A whole-day event stores its length in minutes, so five days is five thousand of them.
        durationMinutes = (java.time.temporal.ChronoUnit.DAYS.between(start, lastDay).toInt() + 1) * 1440,
        allDay = true
    )

    @Test
    fun aSingleDayEventIsABarOfOneColumn() {
        val bars = WeekBars.layout(listOf(allDay("عيد", days[2], days[2])), days)
        assertEquals(1, bars.size)
        assertEquals(2, bars.single().startIndex)
        assertEquals(1, bars.single().span)
    }

    @Test
    fun threeDaysIsOneBarAcrossThreeColumns() {
        val bars = WeekBars.layout(listOf(allDay("رحلة", days[1], days[3])), days)
        assertEquals(1, bars.single().startIndex)
        assertEquals(3, bars.single().span)
    }

    @Test
    fun anEventThatBeganLastWeekRunsToTheEdge() {
        val bars = WeekBars.layout(
            listOf(allDay("مؤتمر", LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 22))),
            days
        )
        assertEquals(0, bars.single().startIndex)
        assertEquals(3, bars.single().span)
    }

    @Test
    fun anEventCoveringTheWholeWeekSpansAllSeven() {
        val bars = WeekBars.layout(
            listOf(allDay("إجازة", LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 28))),
            days
        )
        assertEquals(0, bars.single().startIndex)
        assertEquals(7, bars.single().span)
    }

    @Test
    fun twoOverlappingBarsTakeTwoLanes() {
        val bars = WeekBars.layout(
            listOf(
                allDay("أ", days[0], days[3], id = 1),
                allDay("ب", days[2], days[4], id = 2)
            ),
            days
        )
        assertEquals(setOf(0, 1), bars.map { it.lane }.toSet())
    }

    @Test
    fun barsThatDoNotOverlapShareOneLane() {
        val bars = WeekBars.layout(
            listOf(
                allDay("أ", days[0], days[1], id = 1),
                allDay("ب", days[3], days[4], id = 2)
            ),
            days
        )
        assertTrue(bars.all { it.lane == 0 })
    }

    @Test
    fun aThirdOverlapIsCountedRatherThanDrawn() {
        val events = listOf(
            allDay("أ", days[0], days[5], id = 1),
            allDay("ب", days[0], days[5], id = 2),
            allDay("ج", days[0], days[5], id = 3)
        )
        val bars = WeekBars.layout(events, days)
        assertEquals(2, bars.size)
        assertEquals(1, WeekBars.hidden(events, days))
    }

    @Test
    fun timedEventsAreNotBars() {
        val timed = EventRef(
            id = 9,
            title = "مراجعة",
            start = LocalDateTime.of(days[0], java.time.LocalTime.of(9, 0)),
            durationMinutes = 60,
            allDay = false
        )
        assertTrue(WeekBars.layout(listOf(timed), days).isEmpty())
    }
}
