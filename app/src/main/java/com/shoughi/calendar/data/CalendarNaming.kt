package com.shoughi.calendar.data

import android.content.Context
import com.shoughi.calendar.LanguageSetting
import com.shoughi.calendar.LocaleSupport
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames

/**
 * The name a new calendar gets before he types one: "التقويم", then "تقويم ٢", "تقويم ٣".
 *
 * The words live in the string table, not in code, so an English interface says "Calendar 2" and
 * the digits follow the digit setting rather than the language.
 */
object CalendarNaming {

    fun defaultName(context: Context, index: Int): String {
        // The words come from the app's own language, not the phone's, so the context is wrapped
        // the same way every other screen's is.
        val localized = LocaleSupport.wrap(context)
        if (index == 0) return localized.getString(R.string.calendar_default_name)
        val ordinal = index + 1
        return localized.getString(
            R.string.calendar_default_name_numbered,
            DateNames.digits(ordinal, LanguageSetting.isArabic(context))
        )
    }
}
