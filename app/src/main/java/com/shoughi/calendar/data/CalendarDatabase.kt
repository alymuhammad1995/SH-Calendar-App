package com.shoughi.calendar.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

@Database(entities = [EventEntity::class, CalendarEntity::class, TaskEntity::class, TaskListEntity::class], version = 23, exportSchema = false)
abstract class CalendarDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao

    abstract fun calendarDao(): CalendarDao

    abstract fun taskDao(): TaskDao

    abstract fun taskListDao(): TaskListDao



    companion object {
        @Volatile private var instance: CalendarDatabase? = null

        /** Version 15 gives an event a link of its own, which the editor writes. */
        /** Version 23 lets an event carry the people he invited, and the answer each one gave. */
        val MIGRATION_22_23 = object : androidx.room.migration.Migration(22, 23) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN attendees TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Version 22 gives an event a travel time, so the phone can say when to leave. */
        val MIGRATION_21_22 = object : androidx.room.migration.Migration(21, 22) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN travelMinutes INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 21 puts tasks into lists, and keeps the lists themselves. */
        val MIGRATION_20_21 = object : androidx.room.migration.Migration(20, 21) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN listName TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS task_lists (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL)"
                )
            }
        }

        /** Version 20 lets a task come back instead of ending. */
        val MIGRATION_19_20 = object : androidx.room.migration.Migration(19, 20) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatRule TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatInterval INTEGER NOT NULL DEFAULT 1")
            }
        }

        /** Version 19 lets a task say how much it matters. */
        val MIGRATION_18_19 = object : androidx.room.migration.Migration(18, 19) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 18 gives an event its own time zone. */
        val MIGRATION_17_18 = object : androidx.room.migration.Migration(17, 18) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN zoneId TEXT")
            }
        }

        /** Version 17 gives each calendar its own reminder sound. */
        val MIGRATION_16_17 = object : androidx.room.migration.Migration(16, 17) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE calendars ADD COLUMN soundUri TEXT")
            }
        }

        /** Version 16 is the custom repeat: an interval, a count, and the weekday-of-month rule. */
        val MIGRATION_15_16 = object : androidx.room.migration.Migration(15, 16) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN recurrenceInterval INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE events ADD COLUMN recurrenceCount INTEGER")
                db.execSQL("ALTER TABLE events ADD COLUMN recurrenceWeekday INTEGER")
                db.execSQL("ALTER TABLE events ADD COLUMN recurrenceWeekOfMonth INTEGER")
            }
        }

        val MIGRATION_14_15 = object : androidx.room.migration.Migration(14, 15) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN url TEXT")
            }
        }

        /** Version 14 lets a calendar be linked to one on Google, which is what a sync follows. */
        val MIGRATION_13_14 = object : androidx.room.migration.Migration(13, 14) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE calendars ADD COLUMN googleCalendarId TEXT")
            }
        }

        /** Version 13 keeps a deleted row until the deletion has reached Google. */
        val MIGRATION_12_13 = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN deletedAt INTEGER")
            }
        }

        /** Version 12 stamps every event with when it last changed, which the sync merge compares. */
        val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN modifiedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 11 remembers which Google event a row came from, so a sync updates instead of duplicating. */
        val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN remoteId TEXT")
            }
        }

        /** Version 10 lets one event carry a colour of its own instead of its calendar's. */
        val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN colorArgb INTEGER")
            }
        }

        /** Version 3 adds the end date a split series needs. */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN until TEXT")
            }
        }

        /**
         * Version 5 gives events somewhere to belong. The table is created and the calendar every
         * existing event already points at (calendarId 1) is seeded, so nothing is orphaned.
         */
        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendars` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`colorArgb` INTEGER NOT NULL, " +
                        "`visible` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO calendars (id, name, colorArgb, visible) " +
                        "VALUES (1, 'التقويم', ${com.shoughi.calendar.domain.CalendarPalette.DEFAULT_COLOR_ARGB}, 1)"
                )
            }
        }

        /** Version 6 adds tasks: a title, an optional day, and whether it is done. */
        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`dueDate` TEXT, " +
                        "`done` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_done` ON `tasks` (`done`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dueDate` ON `tasks` (`dueDate`)")
            }
        }

        /** Version 9 lets a repeat count Hijri months and years, not only Gregorian ones. */
        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `events` ADD COLUMN `recurrenceBasis` TEXT NOT NULL DEFAULT 'gregorian'")
            }
        }

        /** Version 8 gives each calendar its own default reminder, the way Google sets them. */
        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `calendars` ADD COLUMN `defaultReminderMinutes` INTEGER NOT NULL DEFAULT 10")
            }
        }

        /** Version 7 gives an event a place, so a place can be written on it and found by search. */
        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `events` ADD COLUMN `location` TEXT")
            }
        }

        /** Version 4 lets an event remind more than once: the extras live in their own column. */
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN extraReminders TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Recurrence arrived in version 2: two columns, no data touched. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE events ADD COLUMN exceptions TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): CalendarDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalendarDatabase::class.java,
                    "sh-calendar.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23).build().also { instance = it }
            }
    }
}

/**
 * A restore replaces everything in one transaction: either the whole backup lands or nothing
 * changes. Replacing cannot duplicate an event, and it cannot leave half a calendar behind.
 */
suspend fun CalendarDatabase.replaceAll(calendars: List<CalendarEntity>, events: List<EventEntity>) =
    withTransaction {
        eventDao().deleteAll()
        calendarDao().deleteAll()
        calendarDao().insertAll(calendars)
        eventDao().insertAll(events)
    }
