package com.shoughi.calendar.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.Ics
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The whole trip through the real database: what one phone exports, another imports, and the event
 * is the same event on the other side.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IcsDatabaseRoundTripTest {

    private val zone = ZoneId.of("Africa/Cairo")
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        CalendarDatabase::class.java
    ).allowMainThreadQueries().build()
    private val dao = database.eventDao()

    @After
    fun close() = database.close()

    @Test
    fun anExportedCalendarComesBackWhole() = runBlocking {
        dao.insert(
            EventEntity(
                title = "اجتماع الفريق",
                startAt = LocalDateTime.of(2026, 12, 24, 9, 30).atZone(zone).toInstant().toEpochMilli(),
                durationMinutes = 90,
                calendarId = 1,
                note = "في المكتب",
                location = "الدقي",
                recurrence = "WEEKLY",
                until = "2027-02-01"
            )
        )
        dao.insert(
            EventEntity(
                title = "إجازة",
                startAt = LocalDateTime.of(2026, 12, 31, 0, 0).atZone(zone).toInstant().toEpochMilli(),
                durationMinutes = 0,
                allDay = true,
                calendarId = 1,
                reminderMinutesBefore = null
            )
        )

        val exported = Ics.write(dao.all().map { IcsMapping.toIcs(it, zone) })
        assertEquals("both events are in the file", 2, Regex("BEGIN:VEVENT").findAll(exported).count())

        val incoming = Ics.read(exported, zone)
        val rows = incoming.map { IcsMapping.toEntity(it, calendarId = 3, zone = zone) }
        dao.insertAll(rows)

        val all = dao.all()
        assertEquals(4, all.size)
        val imported = all.filter { it.calendarId == 3L }
        assertEquals(2, imported.size)
        val meeting = imported.first { it.title == "اجتماع الفريق" }
        assertEquals("WEEKLY", meeting.recurrence)
        assertEquals("2027-02-01", meeting.until)
        assertEquals("في المكتب", meeting.note)
        assertEquals("الدقي", meeting.location)
        assertEquals(90, meeting.durationMinutes)
        val holiday = imported.first { it.title == "إجازة" }
        assertEquals(true, holiday.allDay)
    }
}
