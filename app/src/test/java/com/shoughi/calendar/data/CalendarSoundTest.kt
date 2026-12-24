package com.shoughi.calendar.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.alarm.ReminderChannels
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A calendar keeps the tone it was given, and a calendar that was never given one keeps the default. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CalendarSoundTest {

    private lateinit var database: CalendarDatabase

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CalendarDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun close() = database.close()

    @Test
    fun aNewCalendarSoundsLikeThePhone() = runBlocking {
        val id = database.calendarDao().insert(CalendarEntity(name = "عمل", colorArgb = 0xFF2F6FED))
        assertNull(database.calendarDao().byId(id)!!.soundUri)
    }

    @Test
    fun aChosenToneIsKept() = runBlocking {
        val id = database.calendarDao().insert(CalendarEntity(name = "عائلة", colorArgb = 0xFFE0457B))
        database.calendarDao().setSound(id, ReminderChannels.SILENT)
        assertEquals(ReminderChannels.SILENT, database.calendarDao().byId(id)!!.soundUri)

        database.calendarDao().setSound(id, "content://tone/one")
        assertEquals("content://tone/one", database.calendarDao().byId(id)!!.soundUri)
    }
}
