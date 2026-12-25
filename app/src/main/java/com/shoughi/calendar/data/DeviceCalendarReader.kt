package com.shoughi.calendar.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The calendars already on the phone, read and never written.
 *
 * Samsung, Huawei and Google all keep their calendars in the same place, and this is that place.
 * Reading them means his phone's own calendar is not a second app he has to check: it is a row in
 * this one. Nothing is copied into the app's database, so nothing can go stale: the phone stays the
 * source of truth and a change there shows up on the next read.
 */
object DeviceCalendarReader {

    /** One calendar on the phone: what to call it and what colour it uses. */
    data class Device(val id: Long, val name: String, val colorArgb: Long)

    /** One event on the phone. It has no local row, so its id is negative and it cannot be edited. */
    data class DeviceEvent(
        val id: Long,
        val calendarId: Long,
        val title: String,
        val start: LocalDateTime,
        val durationMinutes: Int,
        val allDay: Boolean,
        val location: String?,
        val note: String?,
        val colorArgb: Long,
        /** True when he has said he is not coming: the phone keeps his own answer on the event. */
        val declined: Boolean = false
    )

    fun allowed(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun calendars(context: Context): List<Device> {
        if (!allowed(context)) return emptyList()
        val found = mutableListOf<Device>()
        runCatching {
            context.contentResolver.query(
                android.provider.CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    android.provider.CalendarContract.Calendars._ID,
                    android.provider.CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    android.provider.CalendarContract.Calendars.CALENDAR_COLOR
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1)?.trim().orEmpty().ifEmpty { "تقويم" }
                    val color = runCatching { cursor.getLong(2) }.getOrDefault(0L)
                    found.add(Device(id, name, if (color == 0L) 0xFF6B7280 else color))
                }
            }
        }
        return found
    }

    /**
     * The events between two days, read through the instances table so a repeating event arrives as
     * the occurrences it actually has rather than as one row with a rule nobody here understands.
     */
    fun events(context: Context, from: LocalDate, to: LocalDate): List<DeviceEvent> {
        if (!allowed(context)) return emptyList()
        val zone = ZoneId.systemDefault()
        val begin = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val found = mutableListOf<DeviceEvent>()
        runCatching {
            context.contentResolver.query(
                android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .appendPath(begin.toString())
                    .appendPath(end.toString())
                    .build(),
                arrayOf(
                    android.provider.CalendarContract.Instances._ID,
                    android.provider.CalendarContract.Instances.CALENDAR_ID,
                    android.provider.CalendarContract.Instances.TITLE,
                    android.provider.CalendarContract.Instances.BEGIN,
                    android.provider.CalendarContract.Instances.END,
                    android.provider.CalendarContract.Instances.ALL_DAY,
                    android.provider.CalendarContract.Instances.EVENT_LOCATION,
                    android.provider.CalendarContract.Instances.DESCRIPTION,
                    android.provider.CalendarContract.Instances.CALENDAR_COLOR,
                    android.provider.CalendarContract.Instances.SELF_ATTENDEE_STATUS
                ),
                null,
                null,
                android.provider.CalendarContract.Instances.BEGIN + " ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val calendarId = cursor.getLong(1)
                    val title = cursor.getString(2)?.trim().orEmpty()
                    if (title.isEmpty()) continue
                    val startMillis = cursor.getLong(3)
                    val endMillis = cursor.getLong(4)
                    val allDay = cursor.getInt(5) == 1
                    val start = LocalDateTime.ofInstant(Instant.ofEpochMilli(startMillis), zone)
                    val minutes = ((endMillis - startMillis) / 60_000L).toInt().coerceAtLeast(15)
                    found.add(
                        DeviceEvent(
                            id = id,
                            calendarId = calendarId,
                            title = title,
                            start = start,
                            durationMinutes = minutes,
                            allDay = allDay,
                            location = cursor.getString(6)?.trim()?.takeIf { it.isNotEmpty() },
                            note = cursor.getString(7)?.trim()?.takeIf { it.isNotEmpty() },
                            colorArgb = runCatching { cursor.getLong(8) }.getOrDefault(0L),
                            // 2 is "declined" in the attendee status the phone stores on the row.
                            declined = runCatching { cursor.getInt(9) == 2 }.getOrDefault(false)
                        )
                    )
                }
            }
        }
        return found
    }
}
