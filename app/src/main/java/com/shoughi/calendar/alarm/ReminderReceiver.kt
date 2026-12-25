package com.shoughi.calendar.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shoughi.calendar.LocaleSupport
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // A receiver gets the raw app context, which follows the device language, so the reminder
        // would come out in English on an English phone. Everything user-visible comes from the
        // Arabic-wrapped context instead.
        val localized = LocaleSupport.wrap(context)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: localized.getString(R.string.app_name)
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, 0L)
        val startAt = intent.getLongExtra(EXTRA_START_AT, 0L)
        val calendarId = intent.getLongExtra(EXTRA_CALENDAR_ID, 1L)
        val sound = intent.getStringExtra(EXTRA_SOUND)
        val leaving = intent.getBooleanExtra(EXTRA_LEAVE, false)

        // Snooze: take the reminder out of the shade and put the same one back ten minutes from now.
        // The alarm it arms posts this same notification when it fires, so nothing else has to know.
        if (intent.action == ACTION_SNOOZE) {
            NotificationManagerCompat.from(context).cancel(eventId.toInt())
            ReminderScheduler(context).snooze(eventId, title, startAt, calendarId, sound)
            return
        }
        val body = if (leaving && startAt > 0) {
            val at = java.time.Instant.ofEpochMilli(startAt).atZone(java.time.ZoneId.systemDefault())
            localized.getString(
                R.string.leave_now_body,
                com.shoughi.calendar.domain.DateNames.clock(
                    at.hour,
                    at.minute,
                    com.shoughi.calendar.LanguageSetting.isArabic(context)
                )
            )
        } else if (startAt > 0) {
            val at = java.time.Instant.ofEpochMilli(startAt).atZone(java.time.ZoneId.systemDefault())
            // The app's language, not the phone's: the date and the clock are written in the same
            // language as the app, so an English app never posts an Arabic reminder.
            com.shoughi.calendar.domain.ReminderText.body(
                date = at.toLocalDate(),
                time = at.toLocalTime(),
                hijriAdjustment = com.shoughi.calendar.ui.HijriAdjustmentSetting.get(context),
                arabic = com.shoughi.calendar.LanguageSetting.isArabic(context)
            )
        } else {
            localized.getString(R.string.reminder_now)
        }
        val channel = ReminderChannels.ensure(
            localized,
            calendarId,
            sound,
            localized.getString(R.string.reminder_channel)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val open = PendingIntent.getActivity(
            context,
            eventId.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, localized.getString(R.string.snooze_ten), snoozeAction(context, eventId, title, startAt))
            .build()

        NotificationManagerCompat.from(context).notify(eventId.toInt(), notification)
    }

    companion object {
        /** True on the one alarm that says it is time to leave, rather than that something starts. */
        const val EXTRA_LEAVE = "leave"

        const val CHANNEL_ID = "event_reminders"
        const val EXTRA_CALENDAR_ID = "calendar_id"
        const val EXTRA_SOUND = "calendar_sound"

        /** The action the notification's snooze button sends back to this receiver. */
        const val ACTION_SNOOZE = "com.shoughi.calendar.action.SNOOZE"

        /**
         * The snooze button's PendingIntent. Its request code lives in its own range, far from the
         * alarms' codes, so a snooze tap can never overwrite a reminder or the other way round.
         */
        private fun snoozeAction(context: Context, eventId: Long, title: String, startAtMillis: Long): PendingIntent {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_START_AT, startAtMillis)
            }
            return PendingIntent.getBroadcast(
                context,
                (SNOOZE_ACTION_REQUEST_BASE + eventId).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private const val SNOOZE_ACTION_REQUEST_BASE = 10_000_000L
        const val EXTRA_EVENT_ID = "event_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_START_AT = "start_at"

        /**
         * A reminder that arrives silently is a missed reminder, so the channel is created at high
         * importance with its own sound and vibration rather than inheriting whatever the default
         * happens to be. Android ignores importance changes on an existing channel, which is why the
         * test asserts what the channel actually carries on the device.
         */
        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_channel)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 250, 250)
                setSound(
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                enableLights(true)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }
}
