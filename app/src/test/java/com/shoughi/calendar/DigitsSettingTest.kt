package com.shoughi.calendar

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.Numerals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Arabic is written in either digit style, and that is his choice rather than a consequence of the
 * language. Everything that prints a number goes through one switch, so this is the only place the
 * choice has to be right.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DigitsSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun arabicCanBeWrittenInEitherStyle() {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        assertEquals("٢٢", DateNames.digits(22, arabic = true))
        DigitsSetting.setForTest(DigitStyle.WESTERN)
        assertEquals("22", DateNames.digits(22, arabic = true))
    }

    @Test
    fun englishIsAlwaysWesternWhateverTheSettingSays() {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        assertEquals("22", DateNames.digits(22, arabic = false))
        DigitsSetting.setForTest(DigitStyle.WESTERN)
        assertEquals("22", DateNames.digits(22, arabic = false))
    }

    @Test
    fun theChoiceIsRemembered() {
        DigitsSetting.set(context, DigitStyle.WESTERN)
        assertEquals(DigitStyle.WESTERN, DigitsSetting.get(context))
        assertEquals("22", DateNames.digits(22, arabic = true))
        DigitsSetting.set(context, DigitStyle.ARABIC_INDIC)
        assertEquals("٢٢", DateNames.digits(22, arabic = true))
    }

    @Test
    fun aDateWrittenInTheChosenDigitsKeepsItsWords() {
        DigitsSetting.setForTest(DigitStyle.WESTERN)
        val hijri = com.shoughi.calendar.domain.HijriConverter.fromGregorian(java.time.LocalDate.of(2026, 12, 22))
        // 22 December 2026 is 13 Rajab 1448: the number changes script, the month name does not.
        assertEquals(13, hijri.day)
        assertEquals("13", DateNames.digits(hijri.day, arabic = true))
        assertEquals("رجب", DateNames.hijriMonth(hijri.month, arabic = true))
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        assertEquals("١٣", DateNames.digits(hijri.day, arabic = true))
    }
}
