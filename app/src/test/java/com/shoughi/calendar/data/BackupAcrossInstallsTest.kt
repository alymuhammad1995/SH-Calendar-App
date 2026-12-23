package com.shoughi.calendar.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.CalendarBackup
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.Recurrence
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * His events have to leave one install and arrive in the next one. This is the proof that does not
 * need a device: two separate database files standing in for two installs, the first one deleted the
 * way an uninstall deletes it, and nothing carried across except the backup text.
 *
 * Android's own uninstall is the platform's behaviour and is proven on a device; what is proven here
 * is that everything the app stores survives the trip through the file, including the things people
 * never think to check: a place, a note, a whole-day event, a repeating series with a skipped day,
 * its end date, and the reminders that have to be armed again on the new install.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupAcrossInstallsTest {

    private val zone: ZoneId = ZoneId.of("Africa/Cairo")

    private val calendars = listOf(
        CalendarInfo(1, "التقويم", 0xFF0F766E, visible = true, defaultReminderMinutes = 10),
        CalendarInfo(2, "شغل", 0xFF2F6FED, visible = false, defaultReminderMinutes = 30)
    )

    private val events = listOf(
        CalendarEvent(
            id = 7,
            title = "اجتماع الفريق",
            start = LocalDateTime.of(2026, 12, 21, 9, 30),
            durationMinutes = 90,
            note = "نراجع خطة الربع الرابع",
            location = "مكتب الجيزة، الدور الثالث",
            reminders = listOf(10, 60),
            calendarId = 2,
            recurrence = Recurrence.WEEKLY,
            exceptions = setOf(LocalDate.of(2026, 12, 28)),
            until = LocalDate.of(2027, 3, 1)
        ),
        CalendarEvent(
            id = 8,
            title = "مؤتمر",
            start = LocalDateTime.of(2026, 12, 22, 0, 0),
            durationMinutes = 2880,
            allDay = true,
            reminders = emptyList(),
            calendarId = 1
        ),
        CalendarEvent(
            id = 9,
            title = "دكتور",
            start = LocalDateTime.of(2026, 12, 19, 17, 0),
            durationMinutes = 45,
            location = "عيادة المهندسين",
            calendarId = 1
        )
    )

    private fun install(fileName: String): CalendarDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.databaseBuilder(context, CalendarDatabase::class.java, fileName)
            .allowMainThreadQueries()
            .build()
    }

    private fun deleteInstall(fileName: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(fileName)
        assertTrue("the install should be gone: $fileName", !context.getDatabasePath(fileName).exists())
    }

    private fun calendarRow(info: CalendarInfo) = CalendarEntity(
        id = info.id,
        name = info.name,
        colorArgb = info.colorArgb,
        visible = info.visible,
        defaultReminderMinutes = info.defaultReminderMinutes
    )

    @Test
    fun hisEventsLeaveOneInstallAndArriveInTheNext() = runBlocking {
        val first = install("install-one.db")
        val firstRepository = EventRepository(first.eventDao(), zone)
        first.calendarDao().insertAll(calendars.map { calendarRow(it) })
        first.eventDao().insertAll(events.map { firstRepository.entityOf(it) })

        // What the backup button writes.
        val text = CalendarBackup.encode(
            calendars = first.calendarDao().all().map {
                CalendarInfo(it.id, it.name, it.colorArgb, it.visible, it.defaultReminderMinutes)
            },
            events = first.eventDao().all().map { firstRepository.domainOf(it) }
        )
        first.close()
        deleteInstall("install-one.db")

        // The next install: a brand new database with nothing in it.
        val second = install("install-two.db")
        val secondRepository = EventRepository(second.eventDao(), zone)
        assertTrue("a fresh install starts empty", second.eventDao().all().isEmpty())

        val backup = CalendarBackup.decode(text)
        assertNotNull("the backup file could not be read", backup)
        suspend fun restore() {
            second.replaceAll(
                calendars = backup!!.calendars.map { calendarRow(it) },
                events = backup.events.map { secondRepository.entityOf(it) }
            )
        }
        restore()

        val restored = second.eventDao().all().map { secondRepository.domainOf(it) }.sortedBy { it.id }
        assertEquals("every event should have come back", events.size, restored.size)
        events.sortedBy { it.id }.zip(restored).forEach { (before, after) ->
            assertEquals(before.title, after.title)
            assertEquals(before.start, after.start)
            assertEquals(before.durationMinutes, after.durationMinutes)
            assertEquals(before.allDay, after.allDay)
            assertEquals(before.note, after.note)
            assertEquals(before.location, after.location)
            assertEquals(before.reminders, after.reminders)
            assertEquals(before.calendarId, after.calendarId)
            assertEquals(before.recurrence, after.recurrence)
            assertEquals(before.exceptions, after.exceptions)
            assertEquals(before.until, after.until)
        }
        val restoredCalendars = second.calendarDao().all().sortedBy { it.id }
        assertEquals("both calendars should have come back", 2, restoredCalendars.size)
        assertEquals(30, restoredCalendars.first { it.id == 2L }.defaultReminderMinutes)

        // Restoring the same file twice replaces rather than duplicates.
        restore()
        assertEquals("a second restore must not duplicate anything", events.size, second.eventDao().all().size)
        second.close()
        deleteInstall("install-two.db")
    }

    @Test
    fun aFileThatIsNotABackupLeavesTheInstallAlone() = runBlocking {
        val install = install("install-three.db")
        val repository = EventRepository(install.eventDao(), zone)
        install.calendarDao().insert(CalendarEntity(id = 1, name = "التقويم", colorArgb = 0xFF0F766E, visible = true))
        install.eventDao().insert(repository.entityOf(events.first()))

        assertNull("a file that is not a backup must not be read as one", CalendarBackup.decode("{ this is not a backup"))
        assertEquals("nothing should have been touched", 1, install.eventDao().all().size)
        install.close()
        deleteInstall("install-three.db")
    }
}
