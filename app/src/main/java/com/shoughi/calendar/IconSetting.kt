package com.shoughi.calendar

import android.content.Context

/**
 * What the launcher icon does: follow the date, the way the iPhone's calendar does, or stay the same
 * every day.
 *
 * The date icon is the one this app was published with and the one he asked for; the fixed icon is
 * there because a launcher that redraws itself every midnight is not to everyone's taste, and the
 * choice belongs to him rather than to the code.
 */
enum class IconMode(val key: String) {
    DATE("date"),
    FIXED("fixed");

    companion object {
        fun from(key: String?): IconMode = entries.firstOrNull { it.key == key } ?: DATE
    }
}

object IconSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "icon-mode"

    fun mode(context: Context): IconMode = IconMode.from(
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
    )

    fun set(context: Context, mode: IconMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.key).apply()
    }
}
