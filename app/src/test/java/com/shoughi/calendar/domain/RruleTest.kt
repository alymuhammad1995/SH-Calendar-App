package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One rule line, written and read the same way in the .ics file and in the Google copy.
 *
 * The app keeps a repeat as separate facts; every other calendar keeps it as one line. If these two
 * ever disagree, an exported series and a synced one would mean different things.
 */
class RruleTest {

    @Test
    fun aPlainWeeklyRuleIsJustItsFrequency() {
        assertEquals("FREQ=WEEKLY", Rrule.build(Recurrence.WEEKLY))
    }

    @Test
    fun everyTwoWeeksCarriesItsInterval() {
        assertEquals("FREQ=WEEKLY;INTERVAL=2", Rrule.build(Recurrence.WEEKLY, interval = 2))
    }

    @Test
    fun theLastThursdayOfTheMonthIsAMonthlyRuleWithADay() {
        assertEquals(
            "FREQ=MONTHLY;BYDAY=-1TH",
            Rrule.build(
                Recurrence.MONTHLY_WEEKDAY,
                weekday = DayOfWeek.THURSDAY,
                weekOfMonth = -1
            )
        )
    }

    @Test
    fun aCountStopsTheSeriesAndLeavesTheDateOut() {
        val line = Rrule.build(
            Recurrence.WEEKLY,
            count = 5,
            until = LocalDate.of(2026, 6, 1)
        )
        assertEquals("FREQ=WEEKLY;COUNT=5", line)
    }

    @Test
    fun anEndDateIsWrittenWithoutDashes() {
        assertEquals(
            "FREQ=DAILY;UNTIL=20260601",
            Rrule.build(Recurrence.DAILY, until = LocalDate.of(2026, 6, 1))
        )
    }

    @Test
    fun aRuleThatDoesNotRepeatHasNoLine() {
        assertNull(Rrule.build(Recurrence.NONE))
    }

    @Test
    fun readingTheLastThursdayBack() {
        val parsed = Rrule.parse("RRULE:FREQ=MONTHLY;BYDAY=-1TH")
        assertEquals("MONTHLY_WEEKDAY", parsed.recurrence)
        assertEquals(DayOfWeek.THURSDAY, parsed.weekday)
        assertEquals(-1, parsed.weekOfMonth)
    }

    @Test
    fun readingAnIntervalAndACountBack() {
        val parsed = Rrule.parse("RRULE:FREQ=WEEKLY;INTERVAL=3;COUNT=7")
        assertEquals("WEEKLY", parsed.recurrence)
        assertEquals(3, parsed.interval)
        assertEquals(7, parsed.count)
    }

    @Test
    fun nonsenseIsTreatedAsNoRepeat() {
        assertEquals("NONE", Rrule.parse("RRULE:FREQ=FORTNIGHTLY").recurrence)
        assertEquals("NONE", Rrule.parse(null).recurrence)
    }

    /** A file written by the app and read back by the app has to come back as the same series. */
    @Test
    fun anIcsFileKeepsTheCustomRule() {
        val written = Ics.write(
            listOf(
                IcsEvent(
                    uid = "one",
                    title = "آخر خميس",
                    start = LocalDateTime.of(2026, 1, 29, 9, 0),
                    durationMinutes = 60,
                    allDay = false,
                    recurrence = "MONTHLY_WEEKDAY",
                    interval = 2,
                    weekday = DayOfWeek.THURSDAY,
                    weekOfMonth = -1
                )
            )
        )
        assertTrue(written.contains("RRULE:FREQ=MONTHLY;INTERVAL=2;BYDAY=-1TH"))

        val read = Ics.read(written).single()
        assertEquals("MONTHLY_WEEKDAY", read.recurrence)
        assertEquals(2, read.interval)
        assertEquals(DayOfWeek.THURSDAY, read.weekday)
        assertEquals(-1, read.weekOfMonth)
    }
}
