package com.shoughi.calendar.ui

import android.content.Context

/**
 * The screen the app opens on. The month is the default because that is what a calendar is for at a
 * glance, and Google makes this a setting for the same reason: a person who lives in the agenda
 * should not have to leave the month every time they open the app.
 *
 * The numbers are the tabs' own order - month, week, day, year, agenda - so the setting and the tab
 * row cannot drift apart.
 */
object DefaultScreenSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "default-screen"

    const val MONTH = 0
    const val WEEK = 1
    const val DAY = 2
    const val YEAR = 3
    const val AGENDA = 4

    val DEFAULT = MONTH

    fun get(context: Context): Int {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT)
        return offered().firstOrNull { it == stored } ?: DEFAULT
    }

    fun set(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply()
    }

    fun offered(): List<Int> = listOf(MONTH, WEEK, DAY, YEAR, AGENDA)
}
