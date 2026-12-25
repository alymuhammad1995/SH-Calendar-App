package com.shoughi.calendar.domain

import android.content.Context

/**
 * The daily backup: whether it runs, and when it last did.
 *
 * Off until he turns it on. A file written behind his back every night is not a favour unless he
 * asked for it, and the row that turns it on says what it does.
 */
object AutoBackupSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val ENABLED = "auto-backup"
    private const val LAST_RUN = "auto-backup-last"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, on).apply()
    }

    /** When the last automatic backup was written, or 0 when none has been. */
    fun lastRun(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_RUN, 0L)

    fun markRun(context: Context, atMillis: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(LAST_RUN, atMillis).apply()
    }
}
