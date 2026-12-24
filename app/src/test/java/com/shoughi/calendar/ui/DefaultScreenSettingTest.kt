package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The screen the app opens on: the month until he says otherwise, and his choice after that. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DefaultScreenSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theMonthIsWhereItOpens() {
        assertEquals(DefaultScreenSetting.MONTH, DefaultScreenSetting.get(context))
    }

    @Test
    fun aChosenScreenIsKept() {
        DefaultScreenSetting.set(context, DefaultScreenSetting.AGENDA)
        assertEquals(DefaultScreenSetting.AGENDA, DefaultScreenSetting.get(context))

        DefaultScreenSetting.set(context, DefaultScreenSetting.WEEK)
        assertEquals(DefaultScreenSetting.WEEK, DefaultScreenSetting.get(context))
    }

    /** A stored number that is not one of the tabs must not leave the app on a screen that is not there. */
    @Test
    fun aStoredScreenThatDoesNotExistFallsBackToTheMonth() {
        context.getSharedPreferences("sh-calendar-settings", Context.MODE_PRIVATE)
            .edit()
            .putInt("default-screen", 42)
            .commit()

        assertEquals(DefaultScreenSetting.MONTH, DefaultScreenSetting.get(context))
    }
}
