package com.shoughi.calendar

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * The language the app is written in comes from its own setting, not from the phone: he reads it in
 * Arabic, and the interface, the notifications and the numbers follow that choice. The system's own
 * text stays in the device language.
 *
 * The default is Arabic, so a fresh install opens the way the app has always opened.
 */
object LocaleSupport {

    fun wrap(base: Context): Context = withLocale(base, LanguageSetting.locale(base))

    fun withLocale(base: Context, locale: java.util.Locale): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }
}
