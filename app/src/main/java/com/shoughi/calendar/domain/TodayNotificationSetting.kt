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
    private const val ON_LOCK_SCREEN = "today-notification-lock"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, on).apply()
    }

    /**
     * Whether the line's words show on the lock screen as well as in the shade.
     *
     * Android has no third-party lock-screen widget since 5.0, so a notification is the only thing
     * an app can put in front of a locked phone. On by default, because a calendar whose whole job is
     * to be glanced at is a calendar that should be glanceable there; off hides the words on the lock
     * screen and leaves the line in the shade.
     */
    fun onLockScreen(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ON_LOCK_SCREEN, true)

    fun setOnLockScreen(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ON_LOCK_SCREEN, on).apply()
    }
}
