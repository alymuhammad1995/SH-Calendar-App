package com.shoughi.calendar.domain

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * When the morning summary rings next.
 *
 * The summary is one notification a day, so the next one is either later today, if the time has not
 * come yet, or tomorrow morning. It is never scheduled for a moment already gone, which is how a
 * daily alarm ends up firing the instant the app is opened.
 */
object MorningSummaryTime {

    val DEFAULT = LocalTime.of(7, 0)

    fun next(time: LocalTime, from: LocalDateTime): LocalDateTime {
        val today = from.toLocalDate().atTime(time)
        return if (today.isAfter(from)) today else today.plusDays(1)
    }

    /** The hour and minute, moved by the arrows, without wrapping into a different day by accident. */
    fun shift(time: LocalTime, hours: Int = 0, minutes: Int = 0): LocalTime {
        var hour = (time.hour + hours).coerceIn(0, 23)
        var minute = time.minute
        if (minutes != 0) {
            minute += minutes
            if (minute >= 60) {
                minute = 0
                hour = (hour + 1).coerceAtMost(23)
            } else if (minute < 0) {
                minute = 45
                hour = (hour - 1).coerceAtLeast(0)
            }
        }
        return LocalTime.of(hour, minute)
    }
}
