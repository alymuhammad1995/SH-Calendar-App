package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * "Every Ramadan" is the thing a Hijri calendar has to be able to say and a Gregorian one cannot.
 * A Hijri monthly series follows Hijri months, a yearly one follows Hijri years, and both keep the
 * day of the month where the target month is long enough.
 */
class HijriRecurrenceTest {

    private val ramadanFirst1447: LocalDate = HijriConverter.toGregorian(HijriDate(1447, 9, 1))

    @Test
    fun aYearlyHijriSeriesLandsOnTheSameHijriDayEveryYear() {
        val start = ramadanFirst1447.atTime(9, 0)
        val dates = RecurrenceExpander.occurrences(
            start = start,
            recurrence = Recurrence.YEARLY,
            exceptions = emptySet(),
            from = start.toLocalDate(),
            to = start.toLocalDate().plusYears(4),
            basis = RecurrenceBasis.HIJRI
        ).map { it.toLocalDate() }
        assertTrue("the series should have several occurrences: $dates", dates.size >= 4)
        dates.forEach { date ->
            val h = HijriConverter.fromGregorian(date)
            assertEquals("every occurrence has to be 1 Ramadan: $date", 9, h.month)
            assertEquals("and on the first of it: $date", 1, h.day)
        }
        // And the Gregorian dates are not a year apart, which is the whole point.
        val gregorianGap = dates[1].toEpochDay() - dates[0].toEpochDay()
        assertFalse("a Hijri year is not 365 days", gregorianGap == 365L || gregorianGap == 366L)
    }

    @Test
    fun theSameEventOnAGregorianBasisDriftsOffRamadan() {
        val start = ramadanFirst1447.atTime(9, 0)
        val next = RecurrenceExpander.occurrences(
            start = start,
            recurrence = Recurrence.YEARLY,
            exceptions = emptySet(),
            from = start.toLocalDate().plusYears(1),
            to = start.toLocalDate().plusYears(1).plusDays(1)
        ).first().toLocalDate()
        assertEquals("a Gregorian yearly repeat is the same day next year", start.toLocalDate().plusYears(1), next)
        val h = HijriConverter.fromGregorian(next)
        assertTrue(
            "and it is no longer the first of Ramadan: $h",
            h.month != 9 || h.day != 1
        )
    }

    @Test
    fun aMonthlyHijriSeriesFollowsHijriMonths() {
        val start = HijriConverter.toGregorian(HijriDate(1448, 7, 5)).atTime(18, 0)
        val dates = RecurrenceExpander.occurrences(
            start = start,
            recurrence = Recurrence.MONTHLY,
            exceptions = emptySet(),
            from = start.toLocalDate(),
            to = start.toLocalDate().plusDays(130),
            basis = RecurrenceBasis.HIJRI
        ).map { it.toLocalDate() }
        assertEquals("five Hijri months in about 130 days", 5, dates.size)
        dates.forEach { date ->
            val h = HijriConverter.fromGregorian(date)
            assertEquals("the day of the Hijri month stays five", 5, h.day)
        }
        assertEquals(listOf(7, 8, 9, 10, 11), dates.map { HijriConverter.fromGregorian(it).month })
    }

    @Test
    fun aSeriesOnTheThirtiethLandsOnTheLastDayOfAShortMonth() {
        val long = (1..12).map { 1448 to it }.first { (y, m) -> HijriConverter.monthLength(y, m) == 30 }
        val start = HijriConverter.toGregorian(HijriDate(long.first, long.second, 30)).atTime(12, 0)
        val next = RecurrenceExpander.occurrences(
            start = start,
            recurrence = Recurrence.MONTHLY,
            exceptions = emptySet(),
            from = start.toLocalDate().plusDays(1),
            to = start.toLocalDate().plusDays(40),
            basis = RecurrenceBasis.HIJRI
        ).first().toLocalDate()
        val h = HijriConverter.fromGregorian(next)
        val length = HijriConverter.monthLength(h.year, h.month)
        assertEquals("it lands on the last day of the next month, not on a day that is not there", length, h.day)
    }

    @Test
    fun skippedOccurrencesStillWorkOnAHijriBasis() {
        val start = ramadanFirst1447.atTime(9, 0)
        val second = RecurrenceExpander.dateFor(start.toLocalDate(), Recurrence.YEARLY, 1, RecurrenceBasis.HIJRI)
        val dates = RecurrenceExpander.occurrences(
            start = start,
            recurrence = Recurrence.YEARLY,
            exceptions = setOf(second),
            from = start.toLocalDate(),
            to = start.toLocalDate().plusYears(4),
            basis = RecurrenceBasis.HIJRI
        ).map { it.toLocalDate() }
        assertFalse("the skipped year must not appear", dates.contains(second))
        assertTrue(dates.size >= 3)
    }

    @Test
    fun theSightingShiftMovesTheCalendarAndTheSeriesFollowsIt() {
        // The sighting moves the calendar, not the event. An event already sitting on a day keeps
        // that real day; what changes is the label it carries and where the next one lands.
        fun series(from: LocalDate, shift: Int) = RecurrenceExpander.occurrences(
            start = from.atTime(9, 0),
            recurrence = Recurrence.YEARLY,
            exceptions = emptySet(),
            from = from.minusDays(30),
            to = from.plusYears(6),
            basis = RecurrenceBasis.HIJRI,
            hijriAdjustment = shift
        ).map { it.toLocalDate() }

        assertEquals(
            "a series already on that day is not moved by the sighting",
            series(ramadanFirst1447, 0),
            series(ramadanFirst1447, 1)
        )

        // With the sighting a day later, the real first of Ramadan is a different Gregorian day,
        // and a series entered on it lands that much later every year.
        val realFirst = HijriConverter.toGregorian(HijriDate(1447, 9, 1), 1)
        val moved = java.time.temporal.ChronoUnit.DAYS.between(ramadanFirst1447, realFirst)
        assertTrue("the shift has to move the calendar: $moved", moved != 0L)
        assertEquals(
            "the series follows the corrected calendar",
            series(ramadanFirst1447, 0).map { it.plusDays(moved) },
            series(realFirst, 1)
        )
    }
}
