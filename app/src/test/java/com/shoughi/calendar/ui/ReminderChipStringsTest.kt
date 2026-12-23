package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The reminder chips are words, so they come from the string table and say the same thing in both
 * languages. A chip with a word written into the code would be one language short.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReminderChipStringsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    @Config(qualifiers = "ar")
    fun theChipsAreArabic() {
        assertEquals("في الموعد", context.getString(R.string.reminder_at_time))
        assertEquals("١٠ دقايق", context.getString(R.string.reminder_min_10))
        assertEquals("٣٠ دقيقة", context.getString(R.string.reminder_min_30))
        assertEquals("ساعة", context.getString(R.string.reminder_hour_one))
        assertEquals("يوم", context.getString(R.string.reminder_day_one))
        assertEquals("بدون تذكير", context.getString(R.string.reminder_none))
        assertEquals("التقويمات", context.getString(R.string.calendars))
        assertEquals("إضافة تقويم", context.getString(R.string.calendar_add))
    }

    @Test
    @Config(qualifiers = "en")
    fun theChipsAreEnglish() {
        assertEquals("At the time", context.getString(R.string.reminder_at_time))
        assertEquals("10 min", context.getString(R.string.reminder_min_10))
        assertEquals("30 min", context.getString(R.string.reminder_min_30))
        assertEquals("1 hour", context.getString(R.string.reminder_hour_one))
        assertEquals("1 day", context.getString(R.string.reminder_day_one))
        assertEquals("Does not repeat", context.getString(R.string.repeat_none))
        assertEquals("Place", context.getString(R.string.quick_add_location))
        assertEquals("Note", context.getString(R.string.quick_add_note))
        assertEquals("No reminder", context.getString(R.string.reminder_none))
        assertEquals("Calendars", context.getString(R.string.calendars))
        assertEquals("Add a calendar", context.getString(R.string.calendar_add))
    }
}
