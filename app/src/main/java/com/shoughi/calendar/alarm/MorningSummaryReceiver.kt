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
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.EventRepository
import com.shoughi.calendar.data.occurrences
import com.shoughi.calendar.domain.DateNames
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * One notification a day, saying what today holds: the first few things by hour and name.
 *
 * Nothing at all when the day is empty, because a notification that says "nothing today" every
 * morning is a notification he turns off within a week. The next one is armed from inside the
 * receiver, so the summary keeps coming without the app ever being opened.
 */
class MorningSummaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val localized = LocaleSupport.wrap(context)
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val arabic = com.shoughi.calendar.LanguageSetting.isArabic(context)
                val body = summaryOf(context, LocalDate.now(), arabic)
                if (body.isNotBlank()) post(localized, body)
            } catch (ignored: Throwable) {
                // A summary that cannot be built must not take the phone's alarm with it.
            } finally {
                MorningSummary.schedule(context)
                pending.finish()
            }
        }
    }

    /** The lines of the summary: hour and title, in the app's language, earliest first. */
    private suspend fun summaryOf(context: Context, today: LocalDate, arabic: Boolean): String {
        val database = CalendarDatabase.get(context)
        val zone = ZoneId.systemDefault()
        val repository = EventRepository(database.eventDao(), zone)
        val adjustment = com.shoughi.calendar.ui.HijriAdjustmentSetting.get(context)
        val entries = database.eventDao().all()
            .map { repository.domainOf(it) }
            .flatMap { event ->
                event.occurrences(today, today, zone, adjustment)
                    .filter { it.toLocalDate() == today }
                    .map { start -> start to event.title }
            }
            .sortedBy { it.first }
        if (entries.isEmpty()) return ""
        return entries.take(SUMMARY_LINES).joinToString("\n") { (start, title) ->
            DateNames.clockCompact(start.hour, start.minute, arabic) + " · " + title
        }
    }

    private fun post(context: Context, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            SUMMARY_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(context.getString(R.string.morning_summary_title))
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(SUMMARY_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.morning_summary_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.morning_summary_channel)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "morning_summary"
        const val SUMMARY_ID = 7001
        const val SUMMARY_LINES = 4
    }
}
