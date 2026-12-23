package com.shoughi.calendar.ui

import android.content.Context
import java.time.DayOfWeek

/**
 * The day a week starts on, kept in preferences so it survives a restart. Saturday is the default
 * because that is the week the app he already uses shows him, and Google makes this a setting too.
 */
object WeekStartSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "week-start"
    val DEFAULT = DayOfWeek.SATURDAY

    private val order = listOf(
        DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )

    fun get(context: Context): DayOfWeek {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return stored?.let { name -> DayOfWeek.entries.firstOrNull { it.name == name } } ?: DEFAULT
    }

    fun set(context: Context, day: DayOfWeek) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, day.name).apply()
    }

    /** The days in the order they are offered, starting from the one the app is used to. */
    fun offered(): List<DayOfWeek> = order
}
