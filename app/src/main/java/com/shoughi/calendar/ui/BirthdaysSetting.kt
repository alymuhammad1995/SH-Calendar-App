package com.shoughi.calendar.ui

import android.content.Context

/**
 * Whether birthdays from the contacts are shown. Off until he asks: reading someone's contacts is
 * something an app is given permission to do, not something it does on its own.
 */
object BirthdaysSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "birthdays"

    fun get(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, shown: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, shown).apply()
    }
}
