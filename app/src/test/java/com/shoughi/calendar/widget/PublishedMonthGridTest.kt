package com.shoughi.calendar.widget

import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.PrimaryCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The widget is a grid of letters over a grid of days, and the two have to agree: the letter in a
 * column must be the weekday of the day in that column. The ported widget carried the published
 * app's ن for Monday while the app's own month screen says ت, which is the kind of thing he sees in
 * one glance, so the letters are now taken from the app's own names and this test pins the columns.
 */
class PublishedMonthGridTest {

    private val firstDayOfWeek = DayOfWeek.SATURDAY

    private fun dayOf(cell: String): Int = cell.map { digit ->
        when (digit) {
            in '٠'..'٩' -> digit - '٠'
            in '0'..'9' -> digit - '0'
            else -> -1
        }
    }.fold(0) { acc, d -> acc * 10 + d }

    @Test
    fun everyColumnCarriesTheLetterOfTheDayUnderIt() {
        val month = YearMonth.of(2026, 12)
        val content = PublishedMonthGrid.build(
            today = LocalDate.of(2026, 12, 21),
            firstDayOfWeek = firstDayOfWeek,
            primaryCalendar = PrimaryCalendar.GREGORIAN
        )
        assertEquals(7, content.headers.size)
        content.cells.forEachIndexed { index, cell ->
            if (cell.isBlank()) return@forEachIndexed
            val date = month.atDay(dayOf(cell))
            val column = index % 7
            assertEquals(
                "day $cell sits in column $column, whose letter has to be its own weekday",
                DateNames.weekday(date.dayOfWeek, true, short = true),
                content.headers[column]
            )
        }
    }

    @Test
    fun theWidgetAndTheMonthScreenPutTheSameDayInTheSameColumn() {
        // The month screen builds its grid with CalendarMath.monthGrid; the widget builds its own.
        // If the two disagree by even one column, the 1st lands under a different weekday on the
        // home screen than it does in the app, which is what he would see first.
        val month = YearMonth.of(2026, 12)
        val screenGrid = CalendarMath.monthGrid(month, firstDayOfWeek)
        val content = PublishedMonthGrid.build(
            today = LocalDate.of(2026, 12, 21),
            firstDayOfWeek = firstDayOfWeek,
            primaryCalendar = PrimaryCalendar.GREGORIAN
        )
        val firstOnScreen = screenGrid.indexOf(month.atDay(1))
        val firstInWidget = content.cells.indexOf("١")
        assertEquals(firstOnScreen, firstInWidget)
        // And every day of the month lands in the same column in both.
        for (day in 1..month.lengthOfMonth()) {
            assertEquals(
                "day $day is in a different column in the widget than on the month screen",
                screenGrid.indexOf(month.atDay(day)),
                content.cells.indexOf(DateNames.digits(day, true))
            )
        }
    }

    @Test
    fun theFirstOfTheMonthSitsUnderItsOwnWeekday() {
        val content = PublishedMonthGrid.build(
            today = LocalDate.of(2026, 12, 21),
            firstDayOfWeek = firstDayOfWeek,
            primaryCalendar = PrimaryCalendar.GREGORIAN
        )
        // 1 December 2026 is a Tuesday, and Saturday is the first column.
        val index = content.cells.indexOf("١")
        assertEquals(3, index)
        assertEquals("ث", content.headers[3])
        assertEquals("س", content.headers[0])
    }

    @Test
    fun theLettersAreTheOnesTheMonthScreenUses() {
        val headers = CalendarMath.weekdayOrder(firstDayOfWeek)
            .map { DateNames.weekday(it, true, short = true) }
        assertEquals(listOf("س", "ح", "ت", "ث", "ر", "خ", "ج"), headers)
        val content = PublishedMonthGrid.build(
            today = LocalDate.of(2026, 12, 21),
            firstDayOfWeek = firstDayOfWeek
        )
        assertEquals(headers, content.headers)
    }

    @Test
    fun todayIsMarkedInTheCellItBelongsTo() {
        val content = PublishedMonthGrid.build(
            today = LocalDate.of(2026, 12, 21),
            firstDayOfWeek = firstDayOfWeek
        )
        assertEquals("٢١", content.cells[content.todayIndex])
        // 21 December 2026 is a Monday; Saturday is the first column, so Monday is the third.
        assertEquals(2, content.todayIndex % 7)
    }

    @Test
    fun theHijriMonthUsesTheSameLettersAndItsOwnDays() {
        val today = LocalDate.of(2026, 12, 21)
        val content = PublishedMonthGrid.build(
            today = today,
            firstDayOfWeek = firstDayOfWeek,
            primaryCalendar = PrimaryCalendar.HIJRI
        )
        val hijri = HijriConverter.fromGregorian(today)
        assertEquals("١", content.cells.first { it.isNotBlank() })
        assertEquals("١٢", content.cells[content.todayIndex])
        assertEquals(hijri.day, dayOf(content.cells[content.todayIndex]))
        assertTrue(content.rows in 5..6)
    }
}
