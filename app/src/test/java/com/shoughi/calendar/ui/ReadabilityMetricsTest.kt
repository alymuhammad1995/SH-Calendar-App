package com.shoughi.calendar.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The floors the year page and the agenda draw at. Both screens were rebuilt because their type was
 * too small to read on a 320dp phone, so the numbers that made them readable are held here: a later
 * change that shrinks them again fails on the JVM, before it reaches a device.
 */
class ReadabilityMetricsTest {

    @Test
    fun theYearDayNumbersStayReadable() {
        assertTrue(
            "year day digits are ${YearMetrics.digitSize.value}sp; below 10sp they read as a smudge",
            YearMetrics.digitSize.value >= 10f
        )
        assertTrue(
            "a year day cell is ${YearMetrics.cellHeight.value}dp tall; the digit and its event dot need 18dp",
            YearMetrics.cellHeight.value >= 18f
        )
        assertTrue(
            "the today circle is ${YearMetrics.todayCircleSize.value}dp; it has to hold a 10sp digit",
            YearMetrics.todayCircleSize.value >= 14f
        )
    }

    @Test
    fun theYearWeekdayLettersStayReadable() {
        assertTrue(
            "weekday letters are ${YearMetrics.weekdayLetterSize.value}sp",
            YearMetrics.weekdayLetterSize.value >= 8f
        )
    }

    @Test
    fun theYearMonthNameStaysReadable() {
        assertTrue(
            "month names are ${YearMetrics.monthNameSize.value}sp",
            YearMetrics.monthNameSize.value >= 11f
        )
    }

    @Test
    fun theYearMarksEventDaysWithADot() {
        assertTrue(
            "the event dot is ${YearMetrics.eventDotSize.value}dp; smaller than 3dp it is invisible at 1x",
            YearMetrics.eventDotSize.value >= 3f
        )
    }

    @Test
    fun theAgendaTitleCarriesTheRow() {
        assertTrue(
            "agenda titles are ${AgendaMetrics.titleSize.value}sp; the title is the primary line",
            AgendaMetrics.titleSize.value >= 14f
        )
        assertTrue(
            "agenda times are ${AgendaMetrics.timeSize.value}sp",
            AgendaMetrics.timeSize.value >= 10f
        )
    }

    @Test
    fun theAgendaListClearsTheAddButton() {
        // The add button is 56dp tall and sits 16dp off the bottom, so anything under 72dp of
        // bottom padding lets the last row slide underneath it.
        assertTrue(
            "the agenda list ends ${AgendaMetrics.listBottomPadding.value}dp above the bottom",
            AgendaMetrics.listBottomPadding.value >= 88f
        )
    }
}
