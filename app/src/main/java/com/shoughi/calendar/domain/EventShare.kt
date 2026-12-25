package com.shoughi.calendar.domain

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * An event as a piece of text to send to someone.
 *
 * What a person needs to be told is when and where, in the words they would use: the day in both
 * calendars, because this app is read in both, then the hours, then the place and the note. Nothing
 * is invented for the occasion: a field the event does not have is a line that is not written.
 */
object EventShare {

    fun text(
        title: String,
        start: LocalDateTime,
        durationMinutes: Int,
        allDay: Boolean,
        location: String?,
        note: String?,
        url: String?,
        arabic: Boolean,
        hijriAdjustment: Int = 0
    ): String {
        val lines = mutableListOf<String>()
        lines += title
        val day = start.toLocalDate()
        lines += dayLine(day, arabic)
        if (allDay) {
            lines += if (arabic) "يوم كامل" else "All day"
        } else {
            val end = start.plusMinutes(durationMinutes.toLong())
            lines += DateNames.clock(start.hour, start.minute, arabic) + " – " +
                DateNames.clock(end.hour, end.minute, arabic)
        }
        location?.takeIf { it.isNotBlank() }?.let { lines += it }
        note?.takeIf { it.isNotBlank() }?.let { lines += it }
        url?.takeIf { it.isNotBlank() }?.let { lines += it }
        return lines.joinToString("\n")
    }

    /** "الخميس ٢٤ ديسمبر ٢٠٢٦" over "١١ رجب ١٤٤٨": the day in both calendars, in one line each. */
    private fun dayLine(day: LocalDate, arabic: Boolean): String {
        val gregorian = DateNames.weekday(day.dayOfWeek, arabic) + " " +
            DateNames.digits(day.dayOfMonth, arabic) + " " +
            DateNames.gregorianMonth(day.month, arabic) + " " +
            DateNames.digits(day.year, arabic)
        val hijri = runCatching { HijriConverter.fromGregorian(day) }.getOrNull() ?: return gregorian
        val hijriLine = DateNames.digits(hijri.day, arabic) + " " +
            DateNames.hijriMonth(hijri.month, arabic) + " " +
            DateNames.digits(hijri.year, arabic)
        return gregorian + " · " + hijriLine
    }
}
