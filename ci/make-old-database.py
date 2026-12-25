"""Builds a database exactly as 1.0.1 left it: schema version 15, with a phone's worth of data in it.

The schema is written out rather than copied from the current app, because the point of the test is
the old one. A row added here is a row the upgrade has to carry.
"""
import sqlite3
import sys
import time

path = sys.argv[1] if len(sys.argv) > 1 else "seed.db"
db = sqlite3.connect(path)

db.executescript(
    """
    CREATE TABLE IF NOT EXISTS `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `startAt` INTEGER NOT NULL, `durationMinutes` INTEGER NOT NULL, `allDay` INTEGER NOT NULL, `reminderMinutesBefore` INTEGER, `extraReminders` TEXT NOT NULL, `calendarId` INTEGER NOT NULL, `note` TEXT, `location` TEXT, `url` TEXT, `recurrence` TEXT NOT NULL, `recurrenceBasis` TEXT NOT NULL, `exceptions` TEXT NOT NULL, `until` TEXT, `colorArgb` INTEGER, `remoteId` TEXT, `createdAt` INTEGER NOT NULL, `modifiedAt` INTEGER NOT NULL, `deletedAt` INTEGER);
    CREATE INDEX IF NOT EXISTS `index_events_startAt` ON `events` (`startAt`);
    CREATE TABLE IF NOT EXISTS `calendars` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `visible` INTEGER NOT NULL, `defaultReminderMinutes` INTEGER, `googleCalendarId` TEXT);
    CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `dueDate` TEXT, `done` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL);
    CREATE INDEX IF NOT EXISTS `index_tasks_done` ON `tasks` (`done`);
    CREATE INDEX IF NOT EXISTS `index_tasks_dueDate` ON `tasks` (`dueDate`);
    """
)

now = int(time.time() * 1000)
start = now + 3 * 24 * 60 * 60 * 1000

db.execute(
    "INSERT INTO calendars (id, name, colorArgb, visible, defaultReminderMinutes, googleCalendarId)"
    " VALUES (1, 'work', 4280391411, 1, 10, NULL)"
)
db.execute(
    "INSERT INTO events (id, title, startAt, durationMinutes, allDay, reminderMinutesBefore,"
    " extraReminders, calendarId, note, location, url, recurrence, recurrenceBasis, exceptions,"
    " until, colorArgb, remoteId, createdAt, modifiedAt, deletedAt)"
    " VALUES (1, 'UpgradeCheck', ?, 60, 0, 10, '1440', 1, 'note kept', 'somewhere',"
    " 'https://example.com/x', 'WEEKLY', 'gregorian', '', NULL, NULL, NULL, ?, ?, NULL)",
    (start, now, now),
)
db.execute(
    "INSERT INTO tasks (id, title, dueDate, done, createdAt) VALUES (1, 'UpgradeTask', '2026-12-26', 0, ?)",
    (now,),
)
db.commit()
db.execute("PRAGMA user_version = 15")
db.commit()
db.close()
print("wrote", path, "at version 15")
