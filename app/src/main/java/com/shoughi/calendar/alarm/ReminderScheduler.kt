package com.shoughi.calendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shoughi.calendar.domain.Reminders

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Arms one reminder. [index] is the reminder's place in the event's sorted list, and it is what
     * keeps two reminders of the same event from replacing each other: the request code carries both.
     */
    fun schedule(
        eventId: Long,
        index: Int,
        title: String,
        startAtMillis: Long,
        triggerAtMillis: Long,
        calendarId: Long = 1,
        sound: String? = null
    ) {
        val pending = pendingIntent(eventId, index, title, startAtMillis, calendarId, sound)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    /**
     * The "time to leave" alarm: it fires when he has to set off to arrive on time.
     *
     * It is its own alarm with its own slot, so it never takes the place of a reminder he set, and
     * the notification it posts says he should be leaving rather than that something is about to
     * start.
     */
    fun scheduleLeave(
        eventId: Long,
        title: String,
        startAtMillis: Long,
        triggerAtMillis: Long,
        calendarId: Long = 1,
        sound: String? = null
    ) {
        val pending = pendingIntent(eventId, TRAVEL_INDEX, title, startAtMillis, calendarId, sound, leave = true)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    /**
     * Snooze: the same reminder, ten minutes later. It is its own alarm with its own request code, so
     * it sits beside the event's reminders instead of replacing one, and it posts the same
     * notification when it fires because it carries the same event, title and start.
     */
    fun snooze(
        eventId: Long,
        title: String,
        startAtMillis: Long,
        calendarId: Long = 1,
        sound: String? = null,
        delayMillis: Long = SNOOZE_DELAY_MS
    ) {
        val pending = pendingIntent(eventId, SNOOZE_INDEX, title, startAtMillis, calendarId, sound)
        val trigger = System.currentTimeMillis() + delayMillis
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    /** The snoozed reminder still waiting, or null when nothing is snoozed for this event. */
    fun armedSnooze(eventId: Long): PendingIntent? = existingPendingIntent(eventId, SNOOZE_INDEX)

    /** True when this reminder's alarm is still armed: its PendingIntent exists on the system. */
    fun isArmed(eventId: Long, index: Int): Boolean = existingPendingIntent(eventId, index) != null

    private fun existingPendingIntent(eventId: Long, index: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            requestCode(eventId, index),
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

    /** Drops every alarm the event could have armed, whatever its reminder list looks like now. */
    fun cancelAll(eventId: Long, reminders: Int = Reminders.MAX) {
        // Through the snooze index inclusive: a snoozed reminder belongs to the event too, and it must
        // not outlive the event it announces.
        for (index in 0..TRAVEL_INDEX) {
            // Cancelling the alarm alone leaves the PendingIntent alive on the system, and with it
            // the receiver behind it. Both have to go.
            existingPendingIntent(eventId, index)?.let { pending ->
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun requestCode(eventId: Long, index: Int): Int = (eventId * Reminders.MAX + index).toInt()

    companion object {
        /** The request-code slot one past the reminders an event may carry, kept for snooze. */
        const val SNOOZE_INDEX = Reminders.MAX

        /** The slot after the snooze, kept for the "time to leave" alarm. */
        const val TRAVEL_INDEX = Reminders.MAX + 1

        /** Ten minutes, the snooze every calendar offers. */
        const val SNOOZE_DELAY_MS = 10L * 60L * 1000L
    }

    private fun pendingIntent(
        eventId: Long,
        index: Int,
        title: String,
        startAtMillis: Long,
        calendarId: Long,
        sound: String?,
        leave: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_EVENT_ID, eventId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_START_AT, startAtMillis)
            // The calendar travels with the alarm: it is what decides which channel rings, and the
            // receiver runs with no screen and no view model to ask.
            putExtra(ReminderReceiver.EXTRA_CALENDAR_ID, calendarId)
            putExtra(ReminderReceiver.EXTRA_SOUND, sound)
            // One slot is the leaving alarm: the receiver says something different for it.
            putExtra(ReminderReceiver.EXTRA_LEAVE, leave)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(eventId, index),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
