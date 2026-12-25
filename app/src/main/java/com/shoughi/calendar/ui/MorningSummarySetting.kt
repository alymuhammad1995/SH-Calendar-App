package com.shoughi.calendar.ui

import android.content.Context
import com.shoughi.calendar.domain.MorningSummaryTime
import java.time.LocalTime

/**
 * The morning summary: one notification a day saying what today holds. Off until he asks, at seven in
 * the morning until he moves it, because a summary that arrives after he has left the house is a
 * summary of yesterday.
 */
object MorningSummarySetting {

    private const val PREFS = "sh-calendar-settings"
    private const val ENABLED = "morning-summary"
    private const val HOUR = "morning-summary-hour"
    private const val MINUTE = "morning-summary-minute"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, on).apply()
    }

    fun time(context: Context): LocalTime {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hour = prefs.getInt(HOUR, MorningSummaryTime.DEFAULT.hour)
        val minute = prefs.getInt(MINUTE, MorningSummaryTime.DEFAULT.minute)
        return runCatching { LocalTime.of(hour, minute) }.getOrDefault(MorningSummaryTime.DEFAULT)
    }

    fun setTime(context: Context, time: LocalTime) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(HOUR, time.hour)
            .putInt(MINUTE, time.minute)
            .apply()
    }
}
