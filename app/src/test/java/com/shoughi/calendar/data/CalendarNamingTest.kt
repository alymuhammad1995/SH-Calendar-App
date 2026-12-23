package com.shoughi.calendar.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.DigitStyle
import com.shoughi.calendar.DigitsSetting
import com.shoughi.calendar.Language
import com.shoughi.calendar.LanguageSetting
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A new calendar's name is written in the app's own language and digits, from the string table, so
 * an English interface never shows an Arabic name. Nothing here is typed into code.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar")
class CalendarNamingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // The language and digit settings are process state, so they go back to Arabic after each test.
    @After
    fun reset() {
        LanguageSetting.set(context, Language.ARABIC)
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
    }

    @Test
    fun theFirstCalendarIsJustTheCalendar() {
        LanguageSetting.set(context, Language.ARABIC)
        assertEquals("التقويم", CalendarNaming.defaultName(context, 0))
    }

    @Test
    fun theThirdCalendarIsNumberedInArabicDigits() {
        LanguageSetting.set(context, Language.ARABIC)
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        assertEquals("تقويم ٣", CalendarNaming.defaultName(context, 2))
    }

    @Test
    fun anEnglishInterfaceNamesItInEnglish() {
        LanguageSetting.set(context, Language.ENGLISH)
        assertEquals("Calendar", CalendarNaming.defaultName(context, 0))
        assertEquals("Calendar 3", CalendarNaming.defaultName(context, 2))
    }
}
