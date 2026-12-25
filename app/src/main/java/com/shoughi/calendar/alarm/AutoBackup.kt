package com.shoughi.calendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.shoughi.calendar.data.BackupFile
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.domain.AutoBackupSetting
import com.shoughi.calendar.domain.MorningSummaryTime
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * The daily backup: one alarm, one file, at three in the morning.
 *
 * Three because nothing is happening then: the phone is charging, the file is written before the
 * day starts, and a backup that interrupts nothing is a backup he never thinks about. The alarm is
 * inexact on purpose — a backup does not need the second — so it needs no exact-alarm permission
 * beyond what the app already holds for reminders.
 */
object AutoBackup {

    /** The hour the file is written, local time. */
    val AT: LocalTime = LocalTime.of(3, 0)

    private const val REQUEST_CODE = 7003

    fun schedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = pendingIntent(context) ?: return
        if (!AutoBackupSetting.enabled(context)) {
            manager.cancel(pending)
            return
        }
        val zone = ZoneId.systemDefault()
        val next = MorningSummaryTime.next(AT, LocalDateTime.now(zone))
            .atZone(zone).toInstant().toEpochMilli()
        // Inexact: a backup has no minute it must land on, and an inexact alarm needs no permission
        // the user has to grant.
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        pendingIntent(context)?.let { manager.cancel(it) }
    }

    /** Writes the file now and books tomorrow. Called by the alarm, and by the row in settings. */
    suspend fun run(context: Context) {
        val appContext = context.applicationContext
        val written = BackupFile.write(
            appContext,
            CalendarDatabase.get(appContext),
            HijriAdjustmentSetting.get(appContext)
        )
        if (written != null) AutoBackupSetting.markRun(appContext, System.currentTimeMillis())
        schedule(appContext)
    }

    private fun pendingIntent(context: Context): PendingIntent? = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, AutoBackupReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
