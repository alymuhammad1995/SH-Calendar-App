package com.shoughi.calendar.ui

import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * What a printed page holds, worked out before anything is drawn.
 *
 * The page is a model rather than a picture: which days, which events on each, and the words at the
 * top. That way what the paper says can be checked without a printer, and the drawing code is only
 * responsible for putting known things in known places.
 */
object PrintSheet {

    /** One day on the sheet: its numbers in both calendars, and what falls on it. */
    data class Day(
        val date: LocalDate,
        val inMonth: Boolean,
        val gregorian: String,
        val hijri: String,
        val events: List<String>
    )

    data class MonthPage(
        val title: String,
        val subtitle: String,
        val weekdays: List<String>,
        val weeks: List<List<Day>>
    )

    /** One line of an agenda: a time and a name, or a day heading when [heading] is true. */
    data class Line(val text: String, val detail: String?, val heading: Boolean)

    data class AgendaPage(val title: String, val subtitle: String, val lines: List<Line>)

    fun monthPage(
        month: YearMonth,
        firstDayOfWeek: DayOfWeek,
        eventsByDate: Map<LocalDate, List<CalendarEvent>>,
        arabic: Boolean,
        hijriAdjustment: Int,
        primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN
    ): MonthPage {
        val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
        val grid = if (hijriPrimary) {
            val anchor = HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment)
            CalendarMath.hijriMonthGrid(anchor.year, anchor.month, firstDayOfWeek, hijriAdjustment)
        } else {
            CalendarMath.monthGrid(month, firstDayOfWeek)
        }
        val hijriFirst = HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment)
        val hijriLast = HijriConverter.fromGregorian(month.atEndOfMonth(), hijriAdjustment)
        val hijriLabel = if (hijriFirst.month == hijriLast.month) {
            DateNames.hijriMonth(hijriFirst.month, arabic) + " " + DateNames.digits(hijriFirst.year, arabic)
        } else {
            DateNames.hijriMonth(hijriFirst.month, arabic) + " – " +
                DateNames.hijriMonth(hijriLast.month, arabic) + " " +
                DateNames.digits(hijriLast.year, arabic)
        }
        val title = if (hijriPrimary) {
            val anchor = HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment)
            DateNames.hijriMonth(anchor.month, arabic) + " " + DateNames.digits(anchor.year, arabic)
        } else {
            DateNames.gregorianMonth(month.month, arabic) + " " + DateNames.digits(month.year, arabic)
        }
        val weeks = grid.chunked(7).map { week ->
            week.map { date ->
                val hijri = HijriConverter.fromGregorian(date, hijriAdjustment)
                val inMonth = if (hijriPrimary) {
                    val anchor = HijriConverter.fromGregorian(month.atDay(1), hijriAdjustment)
                    hijri.month == anchor.month && hijri.year == anchor.year
                } else {
                    YearMonth.from(date) == month
                }
                Day(
                    date = date,
                    inMonth = inMonth,
                    gregorian = DateNames.digits(date.dayOfMonth, arabic),
                    hijri = DateNames.digits(hijri.day, arabic),
                    events = eventsByDate[date].orEmpty()
                        .sortedWith(compareBy({ it.start }, { it.id }))
                        .map { event -> if (event.allDay) event.title else DateNames.clock(event.start.hour, event.start.minute, arabic) + " " + event.title }
                )
            }
        }
        return MonthPage(
            title = title,
            subtitle = if (hijriPrimary) {
                DateNames.gregorianMonth(month.month, arabic) + " " + DateNames.digits(month.year, arabic)
            } else {
                hijriLabel
            },
            weekdays = CalendarMath.weekdayOrder(firstDayOfWeek).map { DateNames.weekday(it, arabic, short = true) },
            weeks = weeks
        )
    }

    fun agendaPage(
        events: List<EventRef>,
        from: LocalDate,
        to: LocalDate,
        arabic: Boolean,
        hijriAdjustment: Int,
        primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN
    ): AgendaPage {
        val inRange = events
            .filter { it.start.toLocalDate() >= from && it.start.toLocalDate() <= to }
            .sortedWith(compareBy({ it.start }, { it.id }))
        val lines = mutableListOf<Line>()
        inRange.groupBy { it.start.toLocalDate() }.forEach { (date, dayEvents) ->
            val hijri = HijriConverter.fromGregorian(date, hijriAdjustment)
            val gregorian = DateNames.digits(date.dayOfMonth, arabic) + " " +
                DateNames.gregorianMonth(date.month, arabic)
            val hijriText = DateNames.digits(hijri.day, arabic) + " " + DateNames.hijriMonth(hijri.month, arabic)
            val primary = if (primaryCalendar == PrimaryCalendar.HIJRI) hijriText else gregorian
            val secondary = if (primaryCalendar == PrimaryCalendar.HIJRI) gregorian else hijriText
            lines += Line(
                text = DateNames.weekday(date.dayOfWeek, arabic) + " " + primary,
                detail = secondary,
                heading = true
            )
            dayEvents.forEach { event ->
                lines += Line(
                    text = if (event.allDay) event.title
                    else DateNames.clock(event.start.hour, event.start.minute, arabic) + " " + event.title,
                    detail = event.location?.takeIf { it.isNotBlank() },
                    heading = false
                )
            }
        }
        val title = DateNames.weekday(from.dayOfWeek, arabic) + " " +
            DateNames.digits(from.dayOfMonth, arabic) + " " +
            DateNames.gregorianMonth(from.month, arabic)
        return AgendaPage(
            title = if (arabic) "الأجندة" else "Agenda",
            subtitle = title + " – " + DateNames.digits(to.dayOfMonth, arabic) + " " +
                DateNames.gregorianMonth(to.month, arabic),
            lines = lines
        )
    }
}
