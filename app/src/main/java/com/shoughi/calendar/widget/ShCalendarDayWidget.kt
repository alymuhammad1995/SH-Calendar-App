package com.shoughi.calendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import com.shoughi.calendar.ui.PrimaryCalendarSetting
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The one-cell widget: today's date in the primary calendar, with the other calendar's day under it.
 *
 * A widget has no process of its own, so two things keep it right while the app is closed: an alarm
 * at the next local midnight that redraws it (and re-arms the one after), and the app telling it to
 * redraw whenever the primary calendar or the sighting adjustment changes.
 */
class ShCalendarDayWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = buildViews(context)
        ids.forEach { manager.updateAppWidget(it, views) }
        scheduleNextTick(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TICK) {
            // Midnight passed: every date widget draws the new day, then waits for the next one.
            CalendarWidgets.refreshAll(context)
            // Midnight is also when the launcher icon moves to the new day, and the app is closed,
            // so this is the safe moment to switch the alias.
            com.shoughi.calendar.IconSwitcher.sync(context)
            scheduleNextTick(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    companion object {

        const val ACTION_TICK = "com.shoughi.calendar.widget.DAY_TICK"

        private const val TICK_REQUEST = 4201

        /**
         * Redraws every copy of this widget now. It reads nothing but the clock and two settings, so
         * it runs on the calling thread: when the sighting adjustment changes, the widget has to be
         * the new date by the time the setting returns, not a moment later.
         */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShCalendarDayWidget::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        internal fun buildViews(context: Context): RemoteViews = render(context, contentFor(context))

        /** Today, read from the phone's own clock and settings at the moment the widget is drawn. */
        internal fun contentFor(context: Context): DayWidgetContent =
            DayWidgetBuilder.build(
                today = LocalDate.now(ZoneId.systemDefault()),
                // The date-only widget follows the app's language too.
                arabic = com.shoughi.calendar.LanguageSetting.isArabic(context),
                hijriAdjustment = HijriAdjustmentSetting.get(context),
                primaryCalendar = PrimaryCalendarSetting.get(context)
            )

        internal fun render(context: Context, content: DayWidgetContent): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_day)
            views.setTextViewText(R.id.widget_day_primary, content.primary)
            views.setTextViewText(R.id.widget_day_secondary, content.secondary)
            val open = Intent(context, MainActivity::class.java)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            views.setOnClickPendingIntent(
                R.id.widget_day_root,
                PendingIntent.getActivity(context, 0, open, flags)
            )
            return views
        }

        /**
         * Arms the redraw at the next local midnight. It is exact where the phone allows exact
         * alarms, because a date widget that turns over an hour late shows yesterday's date, and it
         * falls back to an inexact alarm where it does not, so the widget still changes.
         */
        fun scheduleNextTick(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val trigger = DayWidgetBuilder.nextMidnightMillis(now)
            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            val pending = tickIntent(context)
            if (exactAllowed) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }

        fun cancelTick(context: Context) {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            manager.cancel(tickIntent(context))
        }

        private fun tickIntent(context: Context): PendingIntent {
            val intent = Intent(context, ShCalendarDayWidget::class.java).setAction(ACTION_TICK)
            return PendingIntent.getBroadcast(
                context,
                TICK_REQUEST,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
