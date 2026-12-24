package com.shoughi.calendar.data

import android.content.Context
import com.shoughi.calendar.domain.CalendarPalette
import com.shoughi.calendar.domain.HijriOccasions
import com.shoughi.calendar.domain.NationalOccasions

/**
 * The calendars a fresh install starts with.
 *
 * The occasions calendar ships switched on: the Hijri dates are the reason he asked for this app, so
 * they are there on the first launch and in the list like any other calendar, where he can turn it
 * off. Seeding only runs when the row is missing, so a calendar he turned off stays off.
 */
object CalendarSeed {

    suspend fun ensure(dao: CalendarDao, context: Context) {
        val existing = dao.all()
        if (existing.isEmpty()) {
            dao.insert(
                CalendarEntity(
                    name = CalendarNaming.defaultName(context, 0),
                    colorArgb = CalendarPalette.DEFAULT_COLOR_ARGB
                )
            )
        }
        // The national set is its own row, so he can keep the religious ones and hide these, or the
        // other way round. Same rule: seeded once, and a row he turned off stays off.
        if (dao.all().none { it.name == NationalOccasions.CALENDAR_NAME }) {
            dao.insert(
                CalendarEntity(
                    name = NationalOccasions.CALENDAR_NAME,
                    colorArgb = CalendarPalette.colorFor(1),
                    defaultReminderMinutes = null
                )
            )
        }
        // An install from before the row was renamed keeps the old name otherwise, and the occasions
        // would look like they had been lost: the screen finds them by name.
        dao.rename(HijriOccasions.FORMER_CALENDAR_NAME, HijriOccasions.CALENDAR_NAME)
        if (dao.all().none { it.name == HijriOccasions.CALENDAR_NAME }) {
            dao.insert(
                CalendarEntity(
                    name = HijriOccasions.CALENDAR_NAME,
                    colorArgb = CalendarPalette.colorFor(3),
                    // They are whole days, so a reminder before one would ring at midnight.
                    defaultReminderMinutes = null
                )
            )
        }
    }
}
