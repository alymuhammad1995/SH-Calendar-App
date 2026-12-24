package com.shoughi.calendar.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.HijriOccasions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The occasions calendar ships switched on. That is a fact about the first launch, so it is checked
 * against a real database rather than left to the default value of a constructor: seeding runs on
 * every start, and it must neither skip the row nor switch back on a calendar he turned off.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OccasionsCalendarDefaultTest {

    private lateinit var database: CalendarDatabase
    private lateinit var dao: CalendarDao
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CalendarDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.calendarDao()
    }

    @After
    fun close() = database.close()

    private fun occasions() = runBlocking { dao.all().firstOrNull { it.name == HijriOccasions.CALENDAR_NAME } }

    @Test
    fun aFreshInstallStartsWithTheOccasionsSwitchedOn() {
        runBlocking { CalendarSeed.ensure(dao, context) }
        val row = occasions()
        assertNotNull("the occasions need a row in the calendar list", row)
        assertTrue("the occasions have to ship switched on", row!!.visible)
        assertNull("an all day occasion would ring at midnight", row.defaultReminderMinutes)
        assertEquals(
            "a fresh install gets the default calendar, the religious occasions and the national ones",
            3,
            runBlocking { dao.all() }.size
        )
        val national = runBlocking { dao.all() }.firstOrNull {
            it.name == com.shoughi.calendar.domain.NationalOccasions.CALENDAR_NAME
        }
        assertNotNull("the national occasions need a row of their own", national)
        assertTrue("the national occasions ship switched on", national!!.visible)
        assertNull("an all day occasion would ring at midnight", national.defaultReminderMinutes)
    }

    @Test
    fun seedingTwiceDoesNotAddASecondRow() {
        runBlocking { CalendarSeed.ensure(dao, context); CalendarSeed.ensure(dao, context) }
        assertEquals(1, runBlocking { dao.all() }.count { it.name == HijriOccasions.CALENDAR_NAME })
    }

    @Test
    fun aCalendarHeTurnedOffStaysOff() {
        runBlocking { CalendarSeed.ensure(dao, context) }
        val id = occasions()!!.id
        runBlocking { dao.setVisible(id, false) }
        runBlocking { CalendarSeed.ensure(dao, context) }
        assertTrue("seeding must not switch it back on", !occasions()!!.visible)
    }
}
