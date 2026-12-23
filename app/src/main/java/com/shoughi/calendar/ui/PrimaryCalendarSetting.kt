package com.shoughi.calendar.ui

import android.content.Context
import androidx.annotation.StringRes
import com.shoughi.calendar.R

/**
 * Which calendar is the one he reads first. The primary calendar's number leads the cell and the
 * header and the other follows it, at the same size. This setting decides which is which, in every
 * view and in both widgets.
 */
enum class PrimaryCalendar(val key: String, @StringRes val labelRes: Int) {
    GREGORIAN("gregorian", R.string.primary_gregorian),
    HIJRI("hijri", R.string.primary_hijri);

    companion object {
        /**
         * Gregorian leads and Hijri follows, which is what he asked for on 20 December: "خلي الميلادي
         * هو الأساسي والهجري هو الثانوي". The Hijri date is still on every cell and every header,
         * second, not gone.
         */
        fun from(key: String?): PrimaryCalendar = entries.firstOrNull { it.key == key } ?: GREGORIAN
    }
}

object PrimaryCalendarSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "primary-calendar"

    fun get(context: Context): PrimaryCalendar =
        PrimaryCalendar.from(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun set(context: Context, calendar: PrimaryCalendar) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, calendar.key)
            .apply()
        // Which number leads is drawn on the home screen too.
        com.shoughi.calendar.widget.CalendarWidgets.refreshAll(context)
    }
}
