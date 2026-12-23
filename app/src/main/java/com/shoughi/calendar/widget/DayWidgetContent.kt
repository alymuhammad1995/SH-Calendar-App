package com.shoughi.calendar.widget

import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.PrimaryCalendar
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * What a 1x1 widget can say: two numbers, one above the other, the way the month cell says it. There
 * is no room for a weekday or a month name at one cell, so the numbers carry it and the size carries
 * which is which: the primary calendar's number is the large one and the other sits under it.
 */
data class DayWidgetContent(val primary: String, val secondary: String)

object DayWidgetBuilder {

    fun build(
        today: LocalDate,
        hijriAdjustment: Int = 0,
        primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
        arabic: Boolean = true
    ): DayWidgetContent {
        val hijri = HijriConverter.fromGregorian(today, hijriAdjustment)
        val gregorianDay = DateNames.digits(today.dayOfMonth, arabic)
        val hijriDay = DateNames.digits(hijri.day, arabic)
        return if (primaryCalendar == PrimaryCalendar.HIJRI) {
            DayWidgetContent(primary = hijriDay, secondary = gregorianDay)
        } else {
            DayWidgetContent(primary = gregorianDay, secondary = hijriDay)
        }
    }

    /**
     * The moment the widget has to redraw itself: the next local midnight. A widget is not a running
     * app, so this is the only thing that makes it change the day while the app is closed, and it is
     * computed from the zone's own midnight rather than by adding 24 hours, so a clock change or a
     * daylight saving night still lands on midnight.
     */
    fun nextMidnight(now: ZonedDateTime): ZonedDateTime =
        now.toLocalDate().plusDays(1).atStartOfDay(now.zone)

    /** The same instant as epoch millis, which is what the alarm takes. */
    fun nextMidnightMillis(now: ZonedDateTime): Long = nextMidnight(now).toInstant().toEpochMilli()
}
