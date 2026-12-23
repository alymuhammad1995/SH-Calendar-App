package com.shoughi.calendar

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Which language the app is written in. Arabic is the default and the one he uses, but it is a
 * setting rather than a fact about the app: the interface, the numbers and the dates all follow it.
 *
 * Changing it does not move him off the screen he is on. The screen is redrawn with the other
 * language, and the month, the selected day and the sheet he had open are the same ones, because
 * they live in the view model rather than in the activity.
 */
enum class Language(val tag: String, val arabic: Boolean) {
    ARABIC("ar", true),
    ENGLISH("en", false);

    companion object {
        fun from(tag: String?): Language = entries.firstOrNull { it.tag == tag } ?: ARABIC
    }
}

object LanguageSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "language"

    /**
     * The language in force, as observable state. Changing it repaints the app in place: he stays on
     * the screen he was on, on the same month and the same day, because nothing is recreated.
     */
    var current by androidx.compose.runtime.mutableStateOf(Language.ARABIC)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        current = Language.from(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        )
        loaded = true
    }

    fun get(context: Context): Language {
        load(context)
        return current
    }

    fun isArabic(context: Context): Boolean = get(context).arabic

    fun locale(context: Context): Locale = Locale.forLanguageTag(get(context).tag)

    fun set(context: Context, language: Language) {
        current = language
        loaded = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language.tag)
            .apply()
    }

    /** For tests and previews: set the language without a context to persist to. */
    fun setForTest(language: Language) {
        current = language
        loaded = true
    }
}
