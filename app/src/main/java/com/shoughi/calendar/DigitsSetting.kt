package com.shoughi.calendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shoughi.calendar.domain.Numerals

/**
 * How numbers are written in Arabic: Arabic-Indic digits (٢٢) or Western ones (22). It is its own
 * setting, not a consequence of the language, because he asked for both inside Arabic. English has
 * no such choice: it is always written in Western digits.
 */
enum class DigitStyle(val key: String) {
    ARABIC_INDIC("arabic"),
    WESTERN("western");

    companion object {
        fun from(key: String?): DigitStyle = entries.firstOrNull { it.key == key } ?: ARABIC_INDIC
    }
}

object DigitsSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "digits"

    var current by mutableStateOf(DigitStyle.ARABIC_INDIC)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        current = DigitStyle.from(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        )
        Numerals.arabicIndic = current == DigitStyle.ARABIC_INDIC
        loaded = true
    }

    fun get(context: Context): DigitStyle {
        load(context)
        return current
    }

    /** Applies the setting to the one switch every number goes through. */
    fun apply(context: Context) {
        load(context)
        Numerals.arabicIndic = current == DigitStyle.ARABIC_INDIC
    }

    fun set(context: Context, style: DigitStyle) {
        current = style
        loaded = true
        Numerals.arabicIndic = style == DigitStyle.ARABIC_INDIC
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, style.key)
            .apply()
        // The date on the home screen and on the launcher is written in these digits too.
        com.shoughi.calendar.widget.CalendarWidgets.refreshAll(context)
    }

    fun setForTest(style: DigitStyle) {
        current = style
        loaded = true
        Numerals.arabicIndic = style == DigitStyle.ARABIC_INDIC
    }
}
