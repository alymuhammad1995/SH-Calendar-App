package com.shoughi.calendar.ui

import android.content.Context

/**
 * Whether the week numbers are printed in the margin. Off until he asks for them: a number beside
 * every row is useful to some people and noise to everyone else, which is why Google hides it too.
 */
object WeekNumbersSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "week-numbers"

    fun get(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, shown: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, shown).apply()
    }
}
