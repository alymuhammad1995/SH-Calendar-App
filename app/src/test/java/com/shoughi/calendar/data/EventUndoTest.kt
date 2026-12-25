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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Undoing a delete: the event comes back as itself, with its own id and its own reminders, and a
 * synced event comes back once rather than twice.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EventUndoTest {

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

    private suspend fun addOne(): Long = repository.add(
        QuickEvent(
            title = "مراجعة",
            start = LocalDateTime.of(2026, 12, 24, 9, 0),
            durationMinutes = 60,
            location = "نادي النيل"
        ),
        reminders = listOf(10, 60)
    )

    /** A row that already has a copy on Google, which is what makes a delete a tombstone. */
    private suspend fun addSynced(remoteId: String): Long = database.eventDao().insert(
        EventEntity(
            title = "مراجعة",
            startAt = LocalDateTime.of(2026, 12, 24, 9, 0)
                .atZone(ZoneId.of("Africa/Cairo")).toInstant().toEpochMilli(),
            durationMinutes = 60,
            reminderMinutesBefore = 10,
            remoteId = remoteId
        )
    )

    @Test
    fun aDeletedEventComesBackAsItself() = runBlocking {
        val id = addOne()
        val snapshot = repository.snapshot(id)!!
        repository.delete(id)
        assertNull("the delete really removed it", repository.byId(id))

        repository.restore(snapshot)

        val back = repository.byId(id)!!
        assertEquals(id, back.id)
        assertEquals("مراجعة", back.title)
        assertEquals("نادي النيل", back.location)
        assertEquals(listOf(10, 60), back.reminders)
    }

    @Test
    fun aSyncedEventComesBackOnce() = runBlocking {
        val id = addSynced("google-1")
        assertEquals("google-1", database.eventDao().byId(id)!!.remoteId)

        val snapshot = repository.snapshot(id)!!
        repository.delete(id)
        assertNull(repository.byId(id))
        assertTrue("a synced delete leaves a tombstone", repository.snapshot(id)!!.deletedAt != null)

        repository.restore(snapshot)

        val copies = database.eventDao().allIncludingDeleted().filter { it.remoteId == "google-1" }
        assertEquals(1, copies.size)
        assertNull(copies.single().deletedAt)
    }
}
