package com.shoughi.calendar.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.QuickEvent
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import java.time.DayOfWeek
import java.time.LocalDate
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
 * Changing an event has to change that event, and only the parts the editor owns.
 *
 * Tapping an event used to offer nothing but deleting it, so there was no such thing as an edit and
 * no test for one. This is the editor's save, written down: every field it can change does change,
 * and the series bookkeeping it cannot see is left alone.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EventEditTest {

    private val zone: ZoneId = ZoneId.of("Africa/Cairo")
    private lateinit var database: CalendarDatabase
    private lateinit var repository: EventRepository

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CalendarDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = EventRepository(database.eventDao(), zone)
    }

    @After
    fun close() = database.close()

    private fun addOne(): Long = runBlocking {
        repository.add(
            QuickEvent(
                title = "مراجعة",
                start = LocalDateTime.of(2026, 12, 24, 9, 0),
                durationMinutes = 60,
                location = "نادي النيل"
            ),
            recurrence = Recurrence.NONE,
            reminders = listOf(10)
        )
    }

    @Test
    fun theEditorWritesEveryFieldItOwns() = runBlocking {
        val id = addOne()

        repository.update(
            id = id,
            title = "مراجعة الحسابات",
            start = LocalDateTime.of(2026, 12, 25, 14, 30),
            durationMinutes = 90,
            allDay = false,
            calendarId = 7,
            recurrence = Recurrence.WEEKLY,
            recurrenceBasis = com.shoughi.calendar.domain.RecurrenceBasis.GREGORIAN,
            reminders = listOf(30, 1440),
            location = "المكتب",
            note = "مع أحمد",
            url = "https://example.com/invoice"
        )

        val saved = repository.byId(id)!!
        assertEquals("مراجعة الحسابات", saved.title)
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 30), saved.start)
        assertEquals(90, saved.durationMinutes)
        assertEquals(7L, saved.calendarId)
        assertEquals(Recurrence.WEEKLY, saved.recurrence)
        assertEquals(listOf(30, 1440), saved.reminders)
        assertEquals("المكتب", saved.location)
        assertEquals("مع أحمد", saved.note)
        assertEquals("https://example.com/invoice", saved.url)
    }

    @Test
    fun editingLeavesTheSkippedOccurrencesAndTheEndOfTheSeriesAlone() = runBlocking {
        val id = repository.add(
            QuickEvent(title = "جيم", start = LocalDateTime.of(2026, 12, 24, 7, 0)),
            recurrence = Recurrence.WEEKLY,
            reminders = listOf(10)
        )
        val skipped = LocalDate.of(2026, 12, 31)
        repository.skipOccurrence(id, skipped)

        repository.update(
            id = id,
            title = "جيم الصبح",
            start = LocalDateTime.of(2026, 12, 24, 7, 0),
            durationMinutes = 60,
            allDay = false,
            calendarId = 1,
            recurrence = Recurrence.WEEKLY,
            recurrenceBasis = com.shoughi.calendar.domain.RecurrenceBasis.GREGORIAN,
            reminders = listOf(10),
            location = null,
            note = null,
            url = null
        )

        val saved = repository.byId(id)!!
        assertEquals("جيم الصبح", saved.title)
        assertTrue("a skipped occurrence came back", saved.exceptions.contains(skipped))
    }

    @Test
    fun anEventWithNoReminderStoresNone() = runBlocking {
        val id = addOne()
        repository.update(
            id = id,
            title = "بدون تذكير",
            start = LocalDateTime.of(2026, 12, 24, 9, 0),
            durationMinutes = 60,
            allDay = false,
            calendarId = 1,
            recurrence = Recurrence.NONE,
            recurrenceBasis = com.shoughi.calendar.domain.RecurrenceBasis.GREGORIAN,
            reminders = emptyList(),
            location = null,
            note = null,
            url = null
        )
        val saved = repository.byId(id)!!
        assertTrue("a reminder survived being removed", saved.reminders.isEmpty())
        assertNull(saved.location)
    }

    /** The custom repeat: how often, which turn of the month, and where it stops. */
    @Test
    fun theRepeatRulesSurviveASave() = runBlocking {
        val id = addOne()

        repository.update(
            id = id,
            title = "آخر خميس",
            start = LocalDateTime.of(2026, 1, 29, 9, 0),
            durationMinutes = 60,
            allDay = false,
            calendarId = 1,
            recurrence = Recurrence.MONTHLY_WEEKDAY,
            recurrenceBasis = RecurrenceBasis.GREGORIAN,
            reminders = emptyList(),
            location = null,
            note = null,
            url = null,
            recurrenceInterval = 2,
            recurrenceCount = 6,
            recurrenceWeekday = DayOfWeek.THURSDAY,
            recurrenceWeekOfMonth = -1,
            until = LocalDate.of(2026, 12, 31)
        )

        val event = repository.byId(id)!!
        assertEquals(Recurrence.MONTHLY_WEEKDAY, event.recurrence)
        assertEquals(2, event.recurrenceInterval)
        assertEquals(6, event.recurrenceCount)
        assertEquals(DayOfWeek.THURSDAY, event.recurrenceWeekday)
        assertEquals(-1, event.recurrenceWeekOfMonth)
        assertEquals(LocalDate.of(2026, 12, 31), event.until)
    }

    /** Several reminders, including one at the start and one the app has no chip for. */
    @Test
    fun severalRemindersIncludingTheStartAndACustomOne() = runBlocking {
        val id = addOne()

        repository.update(
            id = id,
            title = "طبيب",
            start = LocalDateTime.of(2026, 1, 5, 9, 0),
            durationMinutes = 60,
            allDay = false,
            calendarId = 1,
            recurrence = Recurrence.NONE,
            recurrenceBasis = RecurrenceBasis.GREGORIAN,
            reminders = listOf(240, 1440, 0),
            location = null,
            note = null,
            url = null
        )

        // Which reminder is stored where is an encoding detail; what matters is that all three
        // come back, including one at the start and one the chips do not offer.
        assertEquals(setOf(240, 1440, 0), repository.byId(id)!!.reminders.toSet())
    }

    /**
     * A zone belongs to the event, not to the phone: nine in the morning in Tokyo is nine in the
     * morning in Tokyo, and the app shows it as two in the morning in Cairo.
     */
    @Test
    fun anEventKeepsItsOwnZone() = runBlocking {
        val id = repository.add(
            QuickEvent(
                title = "رحلة",
                start = LocalDateTime.of(2026, 1, 5, 9, 0),
                durationMinutes = 60
            ),
            zone = java.time.ZoneId.of("Asia/Tokyo")
        )

        val event = repository.byId(id)!!
        assertEquals(java.time.ZoneId.of("Asia/Tokyo"), event.zone)
        assertEquals(LocalDateTime.of(2026, 1, 5, 2, 0), event.start)
    }

    /** An event with no zone of its own is simply where the phone is. */
    @Test
    fun anEventWithoutAZoneTravelsWithThePhone() = runBlocking {
        val id = addOne()
        assertNull(repository.byId(id)!!.zone)
    }
}
