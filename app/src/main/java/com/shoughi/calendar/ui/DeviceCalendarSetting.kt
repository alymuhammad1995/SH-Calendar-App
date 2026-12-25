package com.shoughi.calendar.ui

import android.content.Context

/**
 * Whether the phone's own calendars are shown in the app. Off until he asks, because reading them
 * needs a permission, and a permission is his to give.
 */
object DeviceCalendarSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "device-calendars"
    private const val HIDDEN = "device-calendars-hidden"
    private const val SHOW_DECLINED = "device-calendars-declined"

    fun get(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, shown: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, shown).apply()
    }

    /** Whether the events he has declined are shown. They are shown until he says otherwise. */
    fun declinedShown(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(SHOW_DECLINED, true)

    fun setDeclinedShown(context: Context, shown: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(SHOW_DECLINED, shown).apply()
    }

    /** Which of the phone's calendars he has switched off, by id. */
    fun hidden(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(HIDDEN, emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    fun setHidden(context: Context, id: Long, hidden: Boolean) {
        val current = hidden(context).toMutableSet()
        if (hidden) current.add(id) else current.remove(id)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(HIDDEN, current.map { it.toString() }.toSet())
            .apply()
    }
}
