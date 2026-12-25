package com.shoughi.calendar.domain

import android.content.Context

/**
 * The line in the shade that lists today's events.
 *
 * Off until he turns it on: a notification that never leaves is a notification he did not ask for
 * until he asks for it.
 */
object TodayNotificationSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val ENABLED = "today-notification"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, on).apply()
    }
}
