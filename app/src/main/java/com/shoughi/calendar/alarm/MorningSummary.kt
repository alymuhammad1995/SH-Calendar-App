package com.shoughi.calendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shoughi.calendar.domain.MorningSummaryTime
import com.shoughi.calendar.ui.MorningSummarySetting
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Arms the daily summary, and takes it away when he turns it off.
 *
 * One alarm at a time: the same PendingIntent every day, so arming it twice leaves one alarm rather
 * than two notifications at seven in the morning.
 */
object MorningSummary {

    private const val REQUEST_CODE = 7002

    fun schedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = pendingIntent(context) ?: return
        if (!MorningSummarySetting.enabled(context)) {
            manager.cancel(pending)
            return
        }
        val zone = ZoneId.systemDefault()
        val next = MorningSummaryTime.next(MorningSummarySetting.time(context), LocalDateTime.now(zone))
            .atZone(zone).toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (exact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        pendingIntent(context)?.let { manager.cancel(it) }
    }

    private fun pendingIntent(context: Context): PendingIntent? = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, MorningSummaryReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
