package com.shoughi.calendar.ui

import android.content.Context
import androidx.annotation.StringRes
import com.shoughi.calendar.R

/**
 * How much of a day the month grid shows. These are Apple's three answers in its month view: one
 * indicator for the whole day, one indicator for each event, or the events by name. Google has no
 * such switch, so Apple is the reference here.
 *
 * The words live in the string table rather than here, so the page reads in the app's own language:
 * the button's short form and the full name.
 */
enum class MonthDensity(
    val key: String,
    @StringRes val labelRes: Int,
    @StringRes val shortRes: Int
) {
    COMPACT("compact", R.string.month_density_compact, R.string.month_density_compact_short),
    STACKED("stacked", R.string.month_density_stacked, R.string.month_density_stacked_short),
    DETAILS("details", R.string.month_density_details, R.string.month_density_details_short);

    companion object {
        fun from(key: String?): MonthDensity = entries.firstOrNull { it.key == key } ?: COMPACT
    }
}

/** The chosen density, kept in preferences so it survives a restart, the way the week start does. */
object MonthDensitySetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "month-density"
    val DEFAULT = MonthDensity.COMPACT

    fun get(context: Context): MonthDensity =
        MonthDensity.from(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun set(context: Context, density: MonthDensity) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, density.key).apply()
    }
}
