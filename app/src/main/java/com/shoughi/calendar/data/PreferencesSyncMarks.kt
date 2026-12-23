package com.shoughi.calendar.data

import android.content.Context
import com.shoughi.calendar.google.SyncMarks

/**
 * The sync marks, kept in the app's own preferences.
 *
 * Each calendar gets its own pair, keyed by Google's calendar id, because a cursor from one calendar
 * is meaningless to another.
 */
class PreferencesSyncMarks(private val context: Context) : SyncMarks {

    private val prefs get() = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    override fun lastSyncAt(googleCalendarId: String): Long =
        prefs.getLong("at-" + googleCalendarId, 0L)

    override fun syncToken(googleCalendarId: String): String? =
        prefs.getString("token-" + googleCalendarId, null)

    override fun record(googleCalendarId: String, at: Long, token: String?) {
        prefs.edit().putLong("at-" + googleCalendarId, at).apply {
            if (token == null) remove("token-" + googleCalendarId) else putString("token-" + googleCalendarId, token)
        }.apply()
    }

    private companion object {
        const val NAME = "google-sync-marks"
    }
}
