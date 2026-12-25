package com.shoughi.calendar.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "events", indices = [Index("startAt")])
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startAt: Long,
    val durationMinutes: Int = 60,
    val allDay: Boolean = false,
    val reminderMinutesBefore: Int? = 10,
    /** Reminders after the first, comma separated minutes before the start. */
    val extraReminders: String = "",
    val calendarId: Long = 1,
    val note: String? = null,
    /** Where it happens, as it would be written on a card. */
    val location: String? = null,
    /** A link he attached to the event, as written. */
    val url: String? = null,
    /** NONE, DAILY, WEEKLY, MONTHLY or YEARLY. */
    val recurrence: String = "NONE",
    /** GREGORIAN or HIJRI: which calendar a monthly or yearly repeat counts in. */
    val recurrenceBasis: String = "gregorian",
    /** Comma-separated ISO dates removed from the series. */
    val exceptions: String = "",
    /** Last date the series may occur on, ISO date, or null for no end. */
    val until: String? = null,
    /** Every N days, weeks, months or years. One is the ordinary case. */
    val recurrenceInterval: Int = 1,
    /** How many occurrences the series may have, or null for no count. */
    val recurrenceCount: Int? = null,
    /** MONTHLY_WEEKDAY only: the weekday as ISO 1 (Monday) to 7 (Sunday). */
    val recurrenceWeekday: Int? = null,
    /** MONTHLY_WEEKDAY only: 1 to 4, or -1 for the last such weekday of the month. */
    val recurrenceWeekOfMonth: Int? = null,
    /**
     * The zone the event's wall time belongs to, such as "Asia/Tokyo", or null when the event simply
     * travels with the phone. A flight at nine in the morning is nine in the morning where it leaves.
     */
    val zoneId: String? = null,
    /** Minutes of travel to reach the place, for the "time to leave" alarm. Zero for none. */
    val travelMinutes: Int = 0,
    /** Who is coming and what each one answered, as JSON. Empty when nobody was added. */
    val attendees: String = "",
    /** The colour he picked for this event alone, or null to wear its calendar's colour. */
    val colorArgb: Long? = null,
    /** The event's id on Google's side once it is synced, or null for an event that lives here only. */
    val remoteId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** When this row last changed here. The merge compares it with Google's `updated`. */
    val modifiedAt: Long = System.currentTimeMillis(),
    /**
     * When it was deleted here, if it has a copy on Google. The row stays until the deletion has
     * been sent: a row that is simply gone cannot be told apart from a row that was never synced.
     */
    val deletedAt: Long? = null
)
