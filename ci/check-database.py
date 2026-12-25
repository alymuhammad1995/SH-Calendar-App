"""Reads the phone's database back and says what is in it.

The version is checked, and so are the rows: a migration that keeps the version but loses a title is
not an upgrade, it is a wipe with a receipt.
"""
import sqlite3
import sys

path = sys.argv[1]
expected_version = int(sys.argv[2])

db = sqlite3.connect(path)
version = db.execute("PRAGMA user_version").fetchone()[0]
print("user_version:", version)
if version != expected_version:
    print("expected version", expected_version)
    sys.exit(1)

events = db.execute("SELECT title, location, note, url, recurrence FROM events").fetchall()
tasks = db.execute("SELECT title, dueDate, done FROM tasks").fetchall()
calendars = db.execute("SELECT name FROM calendars").fetchall()
print("events:", events)
print("tasks:", tasks)
print("calendars:", calendars)

titles = [row[0] for row in events]
if "UpgradeCheck" not in titles:
    print("the event did not survive the upgrade")
    sys.exit(1)
if not any(row[0] == "UpgradeTask" for row in tasks):
    print("the task did not survive the upgrade")
    sys.exit(1)
if not any(row[0] == "work" for row in calendars):
    print("the calendar did not survive the upgrade")
    sys.exit(1)

# The columns added since have to be there and be harmless. Before the upgrade they are absent by
# definition, so this part is only asked of a database that has been through it.
if expected_version <= 15:
    print("ok (before the upgrade)")
    sys.exit(0)

columns = [row[1] for row in db.execute("PRAGMA table_info(events)").fetchall()]
for column in ("recurrenceInterval", "recurrenceCount", "recurrenceWeekday", "recurrenceWeekOfMonth", "zoneId", "travelMinutes", "attendees"):
    if column not in columns:
        print("missing column", column)
        sys.exit(1)
task_columns = [row[1] for row in db.execute("PRAGMA table_info(tasks)").fetchall()]
for column in ("priority", "listName", "repeatRule", "repeatInterval"):
    if column not in task_columns:
        print("missing column", column)
        sys.exit(1)
print("ok")
