package com.shoughi.calendar.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.EventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

/** Re-arms every future reminder after a reboot, a clock change or an app update. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = CalendarDatabase.get(appContext)
                val repository = EventRepository(database.eventDao())
                val sounds = database.calendarDao().all().associate { it.id to it.soundUri }
                val scheduler = ReminderScheduler(appContext)
                // The daily backup is booked again too: an alarm does not survive a reboot, and a
                // backup that quietly stopped when the phone restarted is worse than none.
                AutoBackup.schedule(appContext)
                // And the line in the shade, which is rewritten just after midnight each day.
                TodayNotification.schedule(appContext)
                val now = Instant.now()
                repository.upcoming(now).forEach { event ->
                    val zone = java.time.ZoneId.systemDefault()
                    val startAt = event.start.atZone(zone).toInstant().toEpochMilli()
                    event.reminders.sorted().forEachIndexed { index, minutes ->
                        val trigger = event.start.minusMinutes(minutes.toLong()).atZone(zone).toInstant()
                        if (trigger.isAfter(now)) {
                            scheduler.schedule(
                                event.id,
                                index,
                                event.title,
                                startAt,
                                trigger.toEpochMilli(),
                                event.calendarId,
                                sounds[event.calendarId]
                            )
                        }
                    }
                }
                // The morning summary is one alarm a day, and a reboot loses it.
                com.shoughi.calendar.alarm.MorningSummary.schedule(appContext)
                // The date widget's midnight alarm does not survive a reboot, so arm it again.
                com.shoughi.calendar.widget.ShCalendarDayWidget.scheduleNextTick(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
