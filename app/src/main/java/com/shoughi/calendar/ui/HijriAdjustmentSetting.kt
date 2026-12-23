package com.shoughi.calendar.ui

import android.content.Context
import androidx.annotation.StringRes
import com.shoughi.calendar.R

/**
 * The sighting shift: Umm al-Qura is a calculated calendar, and the moon is seen a day before or
 * after it says about once a year. This is the one or two days he can move the Hijri date by, kept
 * in preferences so it survives a restart and carried in the backup file so it survives a restore.
 *
 * It was a clamped field on the view model with no way to reach it, which meant the app claimed a
 * setting it did not have. This is that setting.
 */
object HijriAdjustmentSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "hijri-adjustment"

    const val MIN = -2
    const val MAX = 2
    const val DEFAULT = 0

    fun get(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT).coerceIn(MIN, MAX)

    fun set(context: Context, days: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY, days.coerceIn(MIN, MAX))
            .apply()
        // The whole calendar moves with this, and so does the date on the home screen.
        com.shoughi.calendar.widget.CalendarWidgets.refreshAll(context)
    }

    /**
     * What the setting says in words, so the screen and the sheet cannot describe it differently.
     * The words themselves are in the string table, so they read in the app's own language.
     */
    @StringRes
    fun labelRes(days: Int): Int = when (days) {
        1 -> R.string.hijri_adj_ahead1
        2 -> R.string.hijri_adj_ahead2
        -1 -> R.string.hijri_adj_behind1
        -2 -> R.string.hijri_adj_behind2
        else -> R.string.hijri_adj_none
    }
}
