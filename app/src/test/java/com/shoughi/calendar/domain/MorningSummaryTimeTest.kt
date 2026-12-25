package com.shoughi.calendar.domain

import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The morning summary is one notification a day, and its next one is never a moment already gone:
 * a daily alarm scheduled in the past fires the instant the app is opened.
 */
class MorningSummaryTimeTest {

    private val seven = LocalTime.of(7, 0)

    @Test
    fun beforeTheTimeItComesToday() {
        assertEquals(
            LocalDateTime.of(2026, 12, 25, 7, 0),
            MorningSummaryTime.next(seven, LocalDateTime.of(2026, 12, 25, 5, 30))
        )
    }

    @Test
    fun afterTheTimeItComesTomorrow() {
        assertEquals(
            LocalDateTime.of(2026, 12, 26, 7, 0),
            MorningSummaryTime.next(seven, LocalDateTime.of(2026, 12, 25, 9, 15))
        )
    }

    @Test
    fun atTheExactMomentItWaitsForTomorrow() {
        assertEquals(
            LocalDateTime.of(2026, 12, 26, 7, 0),
            MorningSummaryTime.next(seven, LocalDateTime.of(2026, 12, 25, 7, 0))
        )
    }

    @Test
    fun theHourMovesWithoutLeavingTheDay() {
        assertEquals(LocalTime.of(8, 0), MorningSummaryTime.shift(seven, hours = 1))
        assertEquals(LocalTime.of(6, 0), MorningSummaryTime.shift(seven, hours = -1))
        assertEquals(LocalTime.of(0, 0), MorningSummaryTime.shift(LocalTime.of(0, 0), hours = -1))
        assertEquals(LocalTime.of(23, 0), MorningSummaryTime.shift(LocalTime.of(23, 0), hours = 1))
    }

    @Test
    fun theQuarterHourRollsIntoTheNextHour() {
        assertEquals(LocalTime.of(7, 15), MorningSummaryTime.shift(seven, minutes = 15))
        assertEquals(LocalTime.of(7, 45), MorningSummaryTime.shift(LocalTime.of(7, 30), minutes = 15))
        assertEquals(LocalTime.of(7, 45), MorningSummaryTime.shift(LocalTime.of(8, 0), minutes = -15))
    }
}
