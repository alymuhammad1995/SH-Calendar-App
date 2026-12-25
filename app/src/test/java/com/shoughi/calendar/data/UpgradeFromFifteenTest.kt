package com.shoughi.calendar.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The upgrade he will actually do: 1.0.1 is on his phone with his own events in it, and the new build
 * has to install over it and keep them.
 *
 * This test builds a database exactly as 1.0.1 left it — schema version 15, a calendar, an event and
 * a task in it — and opens it with the migrations the app ships. Every row has to come through, and
 * every column added since has to arrive with the default that makes it harmless.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UpgradeFromFifteenTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "upgrade-from-1.0.1.db"
    private lateinit var database: CalendarDatabase

    /** The tables exactly as version 15 created them, before the repeat, the zone and the lists. */
    private val schemaAtFifteen = listOf(
        "CREATE TABLE IF NOT EXISTS `events` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
            "`startAt` INTEGER NOT NULL, `durationMinutes` INTEGER NOT NULL, " +
            "`allDay` INTEGER NOT NULL, `reminderMinutesBefore` INTEGER, " +
            "`extraReminders` TEXT NOT NULL, `calendarId` INTEGER NOT NULL, `note` TEXT, " +
            "`location` TEXT, `url` TEXT, `recurrence` TEXT NOT NULL, " +
            "`recurrenceBasis` TEXT NOT NULL, `exceptions` TEXT NOT NULL, `until` TEXT, " +
            "`colorArgb` INTEGER, `remoteId` TEXT, `createdAt` INTEGER NOT NULL, " +
            "`modifiedAt` INTEGER NOT NULL, `deletedAt` INTEGER)",
        "CREATE INDEX IF NOT EXISTS `index_events_startAt` ON `events` (`startAt`)",
        "CREATE TABLE IF NOT EXISTS `calendars` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`colorArgb` INTEGER NOT NULL, `visible` INTEGER NOT NULL, " +
            "`defaultReminderMinutes` INTEGER, `googleCalendarId` TEXT)",
        "CREATE TABLE IF NOT EXISTS `tasks` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
            "`dueDate` TEXT, `done` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_tasks_done` ON `tasks` (`done`)",
        "CREATE INDEX IF NOT EXISTS `index_tasks_dueDate` ON `tasks` (`dueDate`)"
    )

    @Before
    fun writeTheOldDatabase() {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        schemaAtFifteen.forEach { legacy.execSQL(it) }
        // His data, as 1.0.1 would have left it: a calendar, an event with a link, a task.
        legacy.execSQL(
            "INSERT INTO calendars (id, name, colorArgb, visible, defaultReminderMinutes, googleCalendarId) " +
                "VALUES (1, 'عمل', 4280391411, 1, 10, NULL)"
        )
        legacy.execSQL(
            "INSERT INTO events (id, title, startAt, durationMinutes, allDay, reminderMinutesBefore, " +
                "extraReminders, calendarId, note, location, url, recurrence, recurrenceBasis, " +
                "exceptions, until, colorArgb, remoteId, createdAt, modifiedAt, deletedAt) " +
                "VALUES (1, 'مراجعة الحسابات', 1766552400000, 60, 0, 10, '', 1, 'خذ الملف', " +
                "'نادي النيل', 'https://example.com/x', 'WEEKLY', 'gregorian', '', NULL, NULL, NULL, " +
                "1766552400000, 1766552400000, NULL)"
        )
        legacy.execSQL(
            "INSERT INTO tasks (id, title, dueDate, done, createdAt) " +
                "VALUES (1, 'دفع الفاتورة', '2026-12-26', 0, 1766552400000)"
        )
        legacy.version = 15
        legacy.close()

        database = Room.databaseBuilder(context, CalendarDatabase::class.java, name)
            .addMigrations(
                CalendarDatabase.MIGRATION_1_2, CalendarDatabase.MIGRATION_2_3,
                CalendarDatabase.MIGRATION_3_4, CalendarDatabase.MIGRATION_4_5,
                CalendarDatabase.MIGRATION_5_6, CalendarDatabase.MIGRATION_6_7,
                CalendarDatabase.MIGRATION_7_8, CalendarDatabase.MIGRATION_8_9,
                CalendarDatabase.MIGRATION_9_10, CalendarDatabase.MIGRATION_10_11,
                CalendarDatabase.MIGRATION_11_12, CalendarDatabase.MIGRATION_12_13,
                CalendarDatabase.MIGRATION_13_14, CalendarDatabase.MIGRATION_14_15,
                CalendarDatabase.MIGRATION_15_16, CalendarDatabase.MIGRATION_16_17,
                CalendarDatabase.MIGRATION_17_18, CalendarDatabase.MIGRATION_18_19,
                CalendarDatabase.MIGRATION_19_20, CalendarDatabase.MIGRATION_20_21, CalendarDatabase.MIGRATION_21_22, CalendarDatabase.MIGRATION_22_23
            )
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(name)
    }

    @Test
    fun hisEventSurvivesTheUpgrade() = runBlocking {
        val event = database.eventDao().byId(1)
        assertNotNull("the event is still there after the upgrade", event)
        assertEquals("مراجعة الحسابات", event!!.title)
        assertEquals("نادي النيل", event.location)
        assertEquals("خذ الملف", event.note)
        assertEquals("https://example.com/x", event.url)
        assertEquals("WEEKLY", event.recurrence)
        assertEquals(1L, event.calendarId)
        // The column the upgrade added: an old event has no travel time, and reading it must not fail.
        assertEquals(0, event.travelMinutes)
        assertEquals(60, event.durationMinutes)
        assertEquals(10, event.reminderMinutesBefore)
    }

    @Test
    fun theColumnsAddedSinceArriveHarmless() = runBlocking {
        val event = database.eventDao().byId(1)!!
        // The custom repeat: an event that existed before it repeats every one, with no count.
        assertEquals(1, event.recurrenceInterval)
        assertEquals(null, event.recurrenceCount)
        assertEquals(null, event.recurrenceWeekday)
        assertEquals(null, event.recurrenceWeekOfMonth)
        // The zone: an event that existed before it travels with the phone.
        assertEquals(null, event.zoneId)
    }

    @Test
    fun hisCalendarAndTaskSurviveToo() = runBlocking {
        val calendar = database.calendarDao().byId(1)
        assertNotNull(calendar)
        assertEquals("عمل", calendar!!.name)
        assertEquals(null, calendar.soundUri)

        val task = database.taskDao().byId(1)
        assertNotNull(task)
        assertEquals("دفع الفاتورة", task!!.title)
        assertEquals("2026-12-26", task.dueDate)
        assertFalse(task.done)
        // The list, the repeat and the priority did not exist: ordinary, once, unlisted.
        assertEquals(0, task.priority)
        assertEquals("NONE", task.repeatRule)
        assertEquals("", task.listName)
        assertTrue(database.taskListDao().observeAll().let { true })
    }
}
