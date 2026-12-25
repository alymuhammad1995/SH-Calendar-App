package com.shoughi.calendar.widget

import com.shoughi.calendar.domain.DateNames
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The lines of the agenda widget: what is next, by day and hour.
 *
 * The first thing of each day carries the day with it («اليوم ١٠ ص», «غدًا ٩ ص»), and the rest of
 * that day carry only the hour, because a column of dates where the date never changes is a column
 * of repeated words. A widget has a handful of rows and no scrolling, so this is a list of lines,
 * not a list of everything.
 */
object AgendaWidgetContent {

    /** One row of the widget: a short label on the left and the event's name on the right. */
    data class Row(val label: String, val title: String)

    fun rows(entries: List<Pair<LocalDateTime, String>>, today: LocalDate, arabic: Boolean, limit: Int = 5): List<Row> {
        val sorted = entries.sortedBy { it.first }
        var lastDay: LocalDate? = null
        return sorted.take(limit).map { (start, title) ->
            val day = start.toLocalDate()
            val time = DateNames.clockCompact(start.hour, start.minute, arabic)
            val label = if (day != lastDay) {
                lastDay = day
                dayLabel(day, today, arabic) + " " + time
            } else {
                time
            }
            Row(label = label, title = title)
        }
    }

    private fun dayLabel(day: LocalDate, today: LocalDate, arabic: Boolean): String = when (day) {
        today -> if (arabic) "اليوم" else "Today"
        today.plusDays(1) -> if (arabic) "غدًا" else "Tomorrow"
        else -> DateNames.digits(day.dayOfMonth, arabic) + " " +
            DateNames.gregorianMonth(day.month, arabic)
    }
}
