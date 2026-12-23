package com.shoughi.calendar.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** How the app decides its colours: follow the phone, or overrule it. */
enum class ThemeMode {
    AUTO, LIGHT, DARK, BLACK;

    /** True when this mode paints dark, whatever the phone is set to. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        AUTO -> systemDark
        LIGHT -> false
        DARK, BLACK -> true
    }

    /** True when this mode asks for the pure black surface rather than the soft dark one. */
    fun isPureBlack(): Boolean = this == BLACK

    companion object {
        fun fromStorage(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: AUTO
    }
}

/**
 * The theme the user chose, held in memory as state so a change repaints the app immediately and
 * kept in preferences so it survives a restart. It is deliberately not tied to the system alone: a
 * phone in light mode must still be able to show the app in dark, and the other way round.
 */
object ThemeSettings {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY_THEME = "theme"

    var mode by mutableStateOf(ThemeMode.AUTO)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, null)
        mode = ThemeMode.fromStorage(stored)
        loaded = true
    }

    fun set(context: Context, newMode: ThemeMode) {
        mode = newMode
        loaded = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, newMode.name).apply()
    }

    /** For tests and previews: set the mode without a context to persist to. */
    fun setForTest(newMode: ThemeMode) {
        mode = newMode
    }
}
