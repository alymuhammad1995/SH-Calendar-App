package com.shoughi.calendar.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The repeat rules beyond "every week": how often, which turn of the month, and where it stops.
 *
 * These are the three questions the editor now asks and the expander has to answer the same way
 * everywhere - the month grid, the week, the agenda and the widget all read these dates.
 */
class CustomRepeatTest {

    private val nine = LocalDateTime.of(2026, 1, 5, 9, 0)

    private fun dates(
        spec: RecurrenceSpec,
        from: LocalDate,
        to: LocalDate,
        start: LocalDateTime = nine
    ) = RecurrenceExpander.occurrences(start = start, spec = spec, from = from, to = to)

    @Test
    fun everyTwoWeeksSkipsTheWeekBetween() {
        val days = dates(
            RecurrenceSpec(recurrence = Recurrence.WEEKLY, interval = 2),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 2, 15)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 19),
                LocalDate.of(2026, 2, 2)
            ),
            days
        )
    }

    @Test
    fun everyThreeDaysIsADailyRuleWithAStep() {
        val days = dates(
            RecurrenceSpec(recurrence = Recurrence.DAILY, interval = 3),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 12)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 8),
                LocalDate.of(2026, 1, 11)
            ),
            days
        )
    }

    @Test
    fun lastThursdayOfEveryMonth() {
        val days = dates(
            RecurrenceSpec(
                recurrence = Recurrence.MONTHLY_WEEKDAY,
                weekday = DayOfWeek.THURSDAY,
                weekOfMonth = -1
            ),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 4, 30)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 29),
                LocalDate.of(2026, 2, 26),
                LocalDate.of(2026, 3, 26),
                LocalDate.of(2026, 4, 30)
            ),
            days
        )
        assertTrue(days.all { it.dayOfWeek == DayOfWeek.THURSDAY })
    }

    @Test
    fun secondTuesdayOfEveryMonth() {
        val days = dates(
            RecurrenceSpec(
                recurrence = Recurrence.MONTHLY_WEEKDAY,
                weekday = DayOfWeek.TUESDAY,
                weekOfMonth = 2
            ),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 3, 31)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 13),
                LocalDate.of(2026, 2, 10),
                LocalDate.of(2026, 3, 10)
            ),
            days
        )
    }

    @Test
    fun aCountStopsTheSeries() {
        val days = dates(
            RecurrenceSpec(recurrence = Recurrence.WEEKLY, count = 3),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 3, 31)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 12),
                LocalDate.of(2026, 1, 19)
            ),
            days
        )
    }

    /**
     * The count is the length of the series, not the length of what is on screen. A series of five
     * that starts in January still has its five spent when the calendar is scrolled to March.
     */
    @Test
    fun theCountIsSpentEvenOutsideTheWindow() {
        val days = dates(
            RecurrenceSpec(recurrence = Recurrence.WEEKLY, count = 5),
            LocalDate.of(2026, 1, 20),
            LocalDate.of(2026, 3, 31)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(LocalDate.of(2026, 1, 26), LocalDate.of(2026, 2, 2)),
            days
        )
    }

    @Test
    fun anEndDateStopsTheSeriesWithAnInterval() {
        val days = dates(
            RecurrenceSpec(
                recurrence = Recurrence.DAILY,
                interval = 2,
                until = LocalDate.of(2026, 1, 10)
            ),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 2, 1)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 7),
                LocalDate.of(2026, 1, 9)
            ),
            days
        )
    }

    @Test
    fun everyOtherMonthKeepsTheDayOfTheMonth() {
        val days = dates(
            RecurrenceSpec(recurrence = Recurrence.MONTHLY, interval = 2),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 6, 30),
            start = LocalDateTime.of(2026, 1, 31, 9, 0)
        ).map { it.toLocalDate() }
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 5, 31)
            ),
            days
        )
    }
}
