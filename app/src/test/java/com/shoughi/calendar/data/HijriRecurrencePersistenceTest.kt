package com.shoughi.calendar.data

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.QuickEvent
import com.shoughi.calendar.domain.Recurrence
import com.shoughi.calendar.domain.RecurrenceBasis
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The basis a repeat counts in has to reach the database and come back, or the row the user typed
 * "every Hijri year" on turns into a Gregorian one the next time the app opens it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HijriRecurrencePersistenceTest {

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
    fun close() {
        database.close()
    }

    private val iftar = QuickEvent(
        title = "إفطار أول رمضان",
        start = LocalDateTime.of(2027, 2, 8, 18, 0),
        durationMinutes = 90
    )

    @Test
    fun aHijriYearlyRepeatComesBackHijri() = runBlocking {
        val id = repository.add(
            iftar,
            recurrence = Recurrence.YEARLY,
            calendarId = 1,
            recurrenceBasis = RecurrenceBasis.HIJRI
        )
        val stored = repository.byId(id)
        assertNotNull(stored)
        assertEquals("the repeat keeps its calendar", RecurrenceBasis.HIJRI, stored!!.recurrenceBasis)
        assertEquals(Recurrence.YEARLY, stored.recurrence)
    }

    @Test
    fun theUpgradeGivesEveryExistingEventTheGregorianBasis() {
        // The database on his phone is at version 8 with real events in it. This builds exactly that
        // table, puts a repeating event in it, and runs the upgrade the app will run on his phone.
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("migration-8-9.db").parentFile?.mkdirs()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("migration-8-9.db")
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "title TEXT NOT NULL, startAt INTEGER NOT NULL, durationMinutes INTEGER NOT NULL, " +
                                "allDay INTEGER NOT NULL, reminderMinutesBefore INTEGER, extraReminders TEXT NOT NULL, " +
                                "calendarId INTEGER NOT NULL, note TEXT, location TEXT, recurrence TEXT NOT NULL, " +
                                "exceptions TEXT NOT NULL, until TEXT, createdAt INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val raw = helper.writableDatabase
        raw.execSQL(
            "INSERT INTO events (title, startAt, durationMinutes, allDay, reminderMinutesBefore, " +
                "extraReminders, calendarId, recurrence, exceptions, createdAt) " +
                "VALUES ('عيد', 1800000000000, 60, 0, 10, '', 1, 'YEARLY', '', 1700000000000)"
        )
        CalendarDatabase.MIGRATION_8_9.migrate(raw)
        raw.query("SELECT recurrence FROM events").use { cursor ->
            assertTrue("the event has to survive the upgrade", cursor.moveToFirst())
            assertEquals("YEARLY", cursor.getString(0))
        }
        raw.query("SELECT recurrenceBasis FROM events").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("gregorian", cursor.getString(0))
        }
        // And the default holds for a row written after the upgrade that does not name a basis.
        raw.execSQL(
            "INSERT INTO events (title, startAt, durationMinutes, allDay, reminderMinutesBefore, " +
                "extraReminders, calendarId, recurrence, exceptions, createdAt) " +
                "VALUES ('بعد الترقية', 1800000000000, 60, 0, 10, '', 1, 'MONTHLY', '', 1700000000000)"
        )
        raw.query("SELECT recurrenceBasis FROM events WHERE title = 'بعد الترقية'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("gregorian", cursor.getString(0))
        }
        helper.close()
    }

}
