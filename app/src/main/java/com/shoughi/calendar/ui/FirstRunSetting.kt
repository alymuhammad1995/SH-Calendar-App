package com.shoughi.calendar.ui

import android.content.Context

/**
 * Whether the first run has been explained yet.
 *
 * One screen, once, on the first open of a fresh install. He should see the calendar the second
 * time he opens the app, not the same three lines again.
 */
object FirstRunSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "first-run-done"

    fun needed(context: Context): Boolean =
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun done(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }

    /** For a test that has to start from a fresh install. */
    fun resetForTest(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
