package com.shoughi.calendar.widget

import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.PrimaryCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * What the one-cell widget says, decided away from the phone so it can be argued with: which number
 * leads, what the sighting adjustment does to the second number, and when the widget has to redraw
 * itself so the date on the home screen is today's.
 */
class DayWidgetBuilderTest {

    private val zone: ZoneId = ZoneId.of("Africa/Cairo")
    private val today = LocalDate.of(2026, 12, 20)

    @Test
    fun theGregorianDayLeadsAndTheHijriDaySitsUnderIt() {
        val content = DayWidgetBuilder.build(today, primaryCalendar = PrimaryCalendar.GREGORIAN)
        val hijri = HijriConverter.fromGregorian(today)
        assertEquals("٢٠", content.primary)
        assertEquals(com.shoughi.calendar.domain.DateNames.digits(hijri.day, true), content.secondary)
    }

    @Test
    fun theHijriDayLeadsWhenThatIsThePrimaryCalendar() {
        val content = DayWidgetBuilder.build(today, primaryCalendar = PrimaryCalendar.HIJRI)
        val hijri = HijriConverter.fromGregorian(today)
        assertEquals(com.shoughi.calendar.domain.DateNames.digits(hijri.day, true), content.primary)
        assertEquals("٢٠", content.secondary)
    }

    @Test
    fun theSightingAdjustmentMovesTheSecondNumber() {
        val plain = DayWidgetBuilder.build(today, hijriAdjustment = 0)
        val advanced = DayWidgetBuilder.build(today, hijriAdjustment = 1)
        assertNotEquals(
            "a day of adjustment has to change the Hijri number the widget shows",
            plain.secondary,
            advanced.secondary
        )
    }

    @Test
    fun theWidgetAsksToBeRedrawnAtTheNextLocalMidnight() {
        val now = ZonedDateTime.of(2026, 12, 20, 23, 59, 59, 0, zone)
        assertEquals(
            ZonedDateTime.of(2026, 12, 21, 0, 0, 0, 0, zone),
            DayWidgetBuilder.nextMidnight(now)
        )
    }

    @Test
    fun theMidnightItAsksForIsAlwaysInTheFuture() {
        // Whatever hour of the day it runs, the redraw is the coming midnight and not one gone by.
        (0..23).forEach { hour ->
            val now = ZonedDateTime.of(2026, 12, 20, hour, 30, 0, 0, zone)
            val next = DayWidgetBuilder.nextMidnight(now)
            assertEquals(0, next.hour)
            assertEquals(0, next.minute)
            org.junit.Assert.assertTrue("$now -> $next", next.isAfter(now))
            org.junit.Assert.assertTrue("$now -> $next", next.isBefore(now.plusDays(2)))
        }
    }

    @Test
    fun theNightTheClocksMoveStillTurnsOverToTheNewDay() {
        // Cairo jumps 00:00 to 01:00 on the last Thursday of April, so that night has no midnight at
        // all. The redraw has to land on the first moment of the new day, whatever hour that is, or
        // the widget would keep showing yesterday for an hour.
        val springForward = ZonedDateTime.of(2026, 4, 23, 22, 0, 0, 0, zone)
        val next = DayWidgetBuilder.nextMidnight(springForward)
        assertEquals(springForward.toLocalDate().plusDays(1), next.toLocalDate())
        assertEquals(next.toLocalDate().atStartOfDay(zone), next)
    }
}
