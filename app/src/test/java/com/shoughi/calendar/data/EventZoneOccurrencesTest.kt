package com.shoughi.calendar.data

import com.shoughi.calendar.domain.Recurrence
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A repeating event that carries its own zone repeats on that zone's clock.
 *
 * The event row stores an instant, and the screen draws the phone's clock, so the two have to be
 * told apart: a nine-in-the-morning Cairo meeting is still nine in the morning in Cairo while he is
 * in Tokyo, and it is the Tokyo clock that moves.
 */
class EventZoneOccurrencesTest {

    private val cairo = ZoneId.of("Africa/Cairo")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    /** Cairo is seven hours behind Tokyo, so nine in Cairo is four in the afternoon in Tokyo. */
    @Test
    fun aWeeklyEventInCairoKeepsItsOwnClockAbroad() {
        val event = CalendarEvent(
            id = 1,
            title = "مراجعة",
            // What the phone in Tokyo shows for the instant of 09:00 in Cairo.
            start = LocalDateTime.of(2026, 1, 5, 16, 0),
            durationMinutes = 60,
            recurrence = Recurrence.WEEKLY,
            zone = cairo
        )

        val days = event.occurrences(
            LocalDate.of(2026, 1, 10),
            LocalDate.of(2026, 1, 20),
            tokyo,
            0
        )

        assertEquals(
            listOf(LocalDate.of(2026, 1, 12), LocalDate.of(2026, 1, 19)),
            days.map { it.toLocalDate() }
        )
        assertEquals(listOf(16, 16), days.map { it.hour })
    }

    /** A late evening in Cairo is already the next morning in Tokyo, and the date has to follow. */
    @Test
    fun anEventCanLandOnTheNextDayAbroad() {
        val event = CalendarEvent(
            id = 2,
            title = "مكالمة",
            // 23:30 in Cairo on 5 January is 06:30 on 6 January in Tokyo.
            start = LocalDateTime.of(2026, 1, 6, 6, 30),
            durationMinutes = 30,
            recurrence = Recurrence.WEEKLY,
            zone = cairo
        )

        val days = event.occurrences(
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 12),
            tokyo,
            0
        )

        assertEquals(listOf(LocalDateTime.of(2026, 1, 6, 6, 30)), days)
    }

    /** An event with no zone of its own is simply where the phone is, and nothing is converted. */
    @Test
    fun anEventWithoutAZoneStaysWhereThePhoneIs() {
        val event = CalendarEvent(
            id = 3,
            title = "غداء",
            start = LocalDateTime.of(2026, 1, 5, 9, 0),
            durationMinutes = 60,
            recurrence = Recurrence.WEEKLY
        )

        val days = event.occurrences(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 20),
            tokyo,
            0
        )

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 12),
                LocalDate.of(2026, 1, 19)
            ),
            days.map { it.toLocalDate() }
        )
        assertEquals(listOf(9, 9, 9), days.map { it.hour })
    }
}
