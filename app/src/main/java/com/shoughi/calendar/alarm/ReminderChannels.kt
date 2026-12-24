package com.shoughi.calendar.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/**
 * The sound a reminder makes is a property of the calendar, the way Google does it: work can ring and
 * family can chime, and the difference is audible before the phone is picked up.
 *
 * Android fixes a channel's sound when the channel is created and ignores every later change, so a
 * calendar that is given a new tone is given a new channel with the tone in its name. The old channel
 * stays behind, empty and harmless, because nothing can delete what it already announced.
 */
object ReminderChannels {

    /** A calendar set to no sound at all: it still vibrates, it just does not ring. */
    const val SILENT = "silent"

    fun idFor(calendarId: Long, sound: String?): String {
        val key = when {
            sound == SILENT -> "silent"
            sound.isNullOrBlank() -> "default"
            else -> "s" + Integer.toHexString(sound.hashCode())
        }
        return "event_reminders_${calendarId}_$key"
    }

    /**
     * Makes sure the channel for this calendar and sound exists, and answers with its id. The id is
     * what the notification is posted on, so the reminder rings the way its calendar was set.
     */
    fun ensure(context: Context, calendarId: Long, sound: String?, name: String): String {
        val id = idFor(calendarId, sound)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return id
        val manager = context.getSystemService(NotificationManager::class.java) ?: return id
        if (manager.getNotificationChannel(id) != null) return id
        val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = name
            // A reminder that arrives silently is a missed reminder, so it vibrates even when the
            // calendar asks for no sound.
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 250, 250)
            if (sound == SILENT) {
                setSound(null, null)
            } else {
                val uri = if (sound.isNullOrBlank()) {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                } else {
                    android.net.Uri.parse(sound)
                }
                setSound(
                    uri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
        return id
    }
}
