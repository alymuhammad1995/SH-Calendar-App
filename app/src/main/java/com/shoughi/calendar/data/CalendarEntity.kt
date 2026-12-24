package com.shoughi.calendar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A calendar an event belongs to: work, family, study. Each one has its own colour, and hiding one
 * hides its events without deleting anything.
 */
@Entity(tableName = "calendars")
data class CalendarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB, stored as a Long so the database and the palette cannot drift apart. */
    val colorArgb: Long,
    val visible: Boolean = true,
    /** Minutes before an event in this calendar reminds by default, or null for no reminder. */
    val defaultReminderMinutes: Int? = 10,
    /**
     * The Google calendar this one is linked to, or null when it lives only on the phone. The link is
     * what a sync follows: without it there is nothing to read from or write to.
     */
    val googleCalendarId: String? = null,
    /**
     * The sound this calendar's reminders make: a ringtone uri, [com.shoughi.calendar.alarm.ReminderChannels.SILENT]
     * for none, or null for the phone's own notification sound.
     */
    val soundUri: String? = null
)
