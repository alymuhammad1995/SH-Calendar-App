package com.shoughi.calendar.ui

import android.content.Context

/**
 * How long a new event runs before he changes it. An hour is what most appointments are; half an
 * hour, or two, is one setting away. The reminder default is not here on purpose: it belongs to the
 * calendar, which is where Google keeps it too, and two places to set one thing is one place too many.
 */
object EventDefaultsSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "default-duration"

    const val DEFAULT = 60

    /** The lengths offered, in minutes, in the order they are read. */
    val offered = listOf(15, 30, 45, 60, 90, 120)

    fun get(context: Context): Int {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT)
        return offered.firstOrNull { it == stored } ?: DEFAULT
    }

    fun set(context: Context, minutes: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, minutes).apply()
    }
}
