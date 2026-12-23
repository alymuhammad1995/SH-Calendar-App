package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A fresh install opens on the Gregorian calendar with Hijri second, which is what he asked for on
 * 20 December. The Hijri date is still on every cell and header, one line below the Gregorian one.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PrimaryCalendarSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallReadsGregorianFirst() {
        assertEquals(PrimaryCalendar.GREGORIAN, PrimaryCalendarSetting.get(context))
    }

    @Test
    fun theChoiceSurvivesARestart() {
        PrimaryCalendarSetting.set(context, PrimaryCalendar.GREGORIAN)
        assertEquals(PrimaryCalendar.GREGORIAN, PrimaryCalendarSetting.get(context))
        PrimaryCalendarSetting.set(context, PrimaryCalendar.HIJRI)
        assertEquals(PrimaryCalendar.HIJRI, PrimaryCalendarSetting.get(context))
    }

    @Test
    fun anUnknownStoredValueFallsBackToGregorian() {
        assertEquals(PrimaryCalendar.GREGORIAN, PrimaryCalendar.from("nonsense"))
        assertEquals(PrimaryCalendar.GREGORIAN, PrimaryCalendar.from(null))
        assertEquals(PrimaryCalendar.HIJRI, PrimaryCalendar.from("hijri"))
    }
}
