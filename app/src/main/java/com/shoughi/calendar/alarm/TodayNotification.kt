package com.shoughi.calendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent as AndroidPendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shoughi.calendar.R
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.EventRepository
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.MorningSummaryTime
import com.shoughi.calendar.domain.TodayNotificationSetting
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Today's events, in one quiet line in the shade.
 *
 * It never rings and it cannot be swiped away while it is on: it is a reference, not an alarm, and a
 * reference that disappears with a careless swipe is one he cannot rely on. It lists the first few
 * events of the day and counts the rest, and it is rewritten when the app opens and just after
 * midnight, so it is never a day out of date.
 */
object TodayNotification {

    const val CHANNEL_ID = "today"
    const val NOTIFICATION_ID = 4702

    /** How many events the line spells out before it starts counting. */
    const val SHOWN = 3

    private const val REFRESH_REQUEST_CODE = 7004

    /** The words for a day: the time and the name of each event, and how many did not fit. */
    fun lines(events: List<EventRef>, arabic: Boolean): List<String> {
        val ordered = events.sortedBy { it.start }
        val shown = ordered.take(SHOWN).map { event ->
            if (event.allDay) {
                event.title
            } else {
                DateNames.clock(event.start.hour, event.start.minute, arabic) + " " + event.title
            }
        }
        val rest = ordered.size - shown.size
        return if (rest > 0) shown + ("+" + DateNames.digits(rest, arabic)) else shown
    }

    /** Public shows the words on a locked phone; private leaves the line in the shade. */
    fun visibility(lockScreen: Boolean): Int =
        if (lockScreen) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE

    /** Writes the line, or takes it away when he has turned it off or the day holds nothing. */
    suspend fun refresh(context: Context) {
        val appContext = context.applicationContext
        val manager = NotificationManagerCompat.from(appContext)
        if (!TodayNotificationSetting.enabled(appContext)) {
            manager.cancel(NOTIFICATION_ID)
            cancelSchedule(appContext)
            return
        }
        val database = CalendarDatabase.get(appContext)
        val repository = EventRepository(database.eventDao())
        val today = LocalDate.now()
        val start = today.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
        val tomorrow = today.plusDays(1)
        val events = runCatching {
            repository.upcoming(start).filter { it.start.isBefore(tomorrow.atStartOfDay()) }
        }.getOrDefault(emptyList())
        val arabic = com.shoughi.calendar.LanguageSetting.current.arabic
        val body = if (events.isEmpty()) {
            appContext.getString(R.string.today_none)
        } else {
            lines(events.map { EventRef(it.id, it.title, it.start, it.durationMinutes, it.allDay) }, arabic)
                .joinToString(" · ")
        }
        ensureChannel(appContext)
        val open = AndroidPendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, Class.forName("com.shoughi.calendar.MainActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            AndroidPendingIntent.FLAG_UPDATE_CURRENT or AndroidPendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_calendar)
            .setContentTitle(appContext.getString(R.string.today_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            // Public or private is the whole of the lock-screen question on Android: the words are
            // shown on a locked phone, or they are not, and the line stays in the shade either way.
            .setVisibility(visibility(TodayNotificationSetting.onLockScreen(appContext)))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
        schedule(appContext)
    }

    /** Books the rewrite just after midnight, when the day it describes has changed. */
    fun schedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = pendingIntent(context) ?: return
        if (!TodayNotificationSetting.enabled(context)) {
            manager.cancel(pending)
            return
        }
        val zone = ZoneId.systemDefault()
        val next = MorningSummaryTime.next(LocalTime.of(0, 5), LocalDateTime.now(zone))
            .atZone(zone).toInstant().toEpochMilli()
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
    }

    fun cancelSchedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        pendingIntent(context)?.let { manager.cancel(it) }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.today_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
        )
    }

    private fun pendingIntent(context: Context): PendingIntent? = PendingIntent.getBroadcast(
        context,
        REFRESH_REQUEST_CODE,
        Intent(context, TodayRefreshReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
