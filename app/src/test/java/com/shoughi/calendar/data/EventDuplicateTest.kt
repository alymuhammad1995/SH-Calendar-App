package com.shoughi.calendar.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.QuickEvent
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A copy of an event is its own event: same details, new identity, and nothing waiting to be synced. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EventDuplicateTest {

    private lateinit var database: CalendarDatabase
    private lateinit var repository: EventRepository

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CalendarDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = EventRepository(database.eventDao(), ZoneId.of("Africa/Cairo"))
    }

    @After
    fun close() = database.close()

    @Test
    fun aCopyKeepsTheDetailsAndTakesANewId() = runBlocking {
        val id = repository.add(
            QuickEvent(
                title = "مراجعة",
                start = LocalDateTime.of(2026, 12, 24, 9, 0),
                durationMinutes = 45,
                location = "نادي النيل"
            ),
            reminders = listOf(10, 60)
        )

        val copyId = repository.duplicate(id)!!
        assertNotEquals(id, copyId)

        val original = repository.byId(id)!!
        val copy = repository.byId(copyId)!!
        assertEquals(original.title, copy.title)
        assertEquals(original.start, copy.start)
        assertEquals(original.durationMinutes, copy.durationMinutes)
        assertEquals(original.location, copy.location)
        assertEquals(original.reminders, copy.reminders)
    }

    @Test
    fun aCopyIsNotASyncedEvent() = runBlocking {
        val id = database.eventDao().insert(
            EventEntity(
                title = "مراجعة",
                startAt = LocalDateTime.of(2026, 12, 24, 9, 0)
                    .atZone(ZoneId.of("Africa/Cairo")).toInstant().toEpochMilli(),
                remoteId = "google-9"
            )
        )
        val copyId = repository.duplicate(id)!!
        assertNull(repository.byId(copyId)!!.let { database.eventDao().byIdIncludingDeleted(copyId)!!.remoteId })
    }

    @Test
    fun aCopyOfASeriesHasNoSkippedDates() = runBlocking {
        val id = repository.add(
            QuickEvent(
                title = "أسبوعي",
                start = LocalDateTime.of(2026, 12, 24, 9, 0),
                durationMinutes = 60
            ),
            recurrence = com.shoughi.calendar.domain.Recurrence.WEEKLY
        )
        repository.skipOccurrence(id, java.time.LocalDate.of(2026, 12, 31))
        val copyId = repository.duplicate(id)!!
        assertTrue(repository.byId(copyId)!!.exceptions.isEmpty())
    }
}
