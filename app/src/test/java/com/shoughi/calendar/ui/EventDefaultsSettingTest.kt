package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A new event runs an hour until he says otherwise, and his choice is kept. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EventDefaultsSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun anHourIsTheDefaultLength() {
        assertEquals(60, EventDefaultsSetting.get(context))
    }

    @Test
    fun aChosenLengthIsKept() {
        EventDefaultsSetting.set(context, 90)
        assertEquals(90, EventDefaultsSetting.get(context))
    }

    @Test
    fun aStoredLengthThatIsNotOfferedFallsBackToTheHour() {
        context.getSharedPreferences("sh-calendar-settings", Context.MODE_PRIVATE)
            .edit()
            .putInt("default-duration", 7)
            .commit()
        assertEquals(60, EventDefaultsSetting.get(context))
    }
}
