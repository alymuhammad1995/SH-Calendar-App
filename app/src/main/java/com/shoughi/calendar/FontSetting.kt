package com.shoughi.calendar

import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The typeface the app is written in, as the four pairings the old app shipped: an Arabic face for
 * the Arabic and a Latin face for the Latin letters and the numbers. The names are the pairings'
 * own names and are written the same way in both languages, the way the phone names a font.
 *
 * This is the old app's list in the old app's order, and the old app's default: Inter with Noto
 * Sans Arabic, which is the closest open equivalent to Apple's SF Arabic.
 */
enum class AppFont(
    val key: String,
    val label: String,
    @FontRes val familyRes: Int,
    @FontRes val latinRes: Int
) {
    PLEX("plex", "Inter + Plex", R.font.plex_ar, R.font.inter),
    NOTO("noto", "Inter + Noto", R.font.noto_ar, R.font.inter),
    ALMARAI("almarai", "Inter + Almarai", R.font.almarai, R.font.inter),
    PUBLIC("public", "Public Sans + Almarai", R.font.almarai, R.font.publicsans);

    companion object {
        fun from(key: String?): AppFont = entries.firstOrNull { it.key == key } ?: NOTO
    }
}

/**
 * Kept in preferences like the other settings, and held as observable state so picking a font
 * repaints the app in place: he stays on the sheet he picked it from and sees the words change
 * under his finger.
 */
object FontSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "font"

    /** Inter with Noto Sans Arabic, the old app's default. */
    val DEFAULT = AppFont.NOTO

    var current by mutableStateOf(DEFAULT)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        current = AppFont.from(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        )
        loaded = true
    }

    fun get(context: Context): AppFont {
        load(context)
        return current
    }

    fun set(context: Context, font: AppFont) {
        current = font
        loaded = true
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, font.key)
            .apply()
    }

    /** For tests and previews: set the font without a context to persist to. */
    fun setForTest(font: AppFont) {
        current = font
        loaded = true
    }
}
