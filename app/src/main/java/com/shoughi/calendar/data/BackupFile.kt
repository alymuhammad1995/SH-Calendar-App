package com.shoughi.calendar.data

import android.content.Context
import com.shoughi.calendar.domain.CalendarBackup
import com.shoughi.calendar.domain.CalendarInfo
import java.io.File

/**
 * The backup file itself: one JSON file in the app's own folder, written the same way whether he
 * asked for it or the daily job did.
 *
 * Both paths go through here so the two cannot drift: a backup taken at three in the morning holds
 * exactly what one taken by hand holds, and a restore cannot tell which wrote the file.
 */
object BackupFile {

    fun file(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, CalendarBackup.FILE_NAME)

    /** Writes every calendar and every event to the file. Null when the write did not happen. */
    suspend fun write(context: Context, database: CalendarDatabase, hijriAdjustment: Int): File? =
        runCatching {
            val calendars = database.calendarDao().all().map {
                CalendarInfo(it.id, it.name, it.colorArgb, it.visible, it.defaultReminderMinutes, it.soundUri)
            }
            val repository = EventRepository(database.eventDao())
            val events = database.eventDao().all().map { repository.domainOf(it) }
            val file = file(context)
            file.writeText(
                CalendarBackup.encode(
                    calendars = calendars,
                    events = events,
                    hijriAdjustment = hijriAdjustment
                )
            )
            file
        }.getOrNull()
}
