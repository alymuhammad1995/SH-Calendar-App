package com.shoughi.calendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.EventRepository
import com.shoughi.calendar.data.occurrences
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * What is next, on the home screen: the next few things by day and hour.
 *
 * A widget has no process of its own, so it reads the phone's database each time it is drawn and
 * redraws at midnight, which is when "today" and "tomorrow" change meaning. Five rows is what fits
 * in a card; a widget that scrolls is a widget that is really an app.
 */
class ShCalendarAgendaWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = render(context)
        ids.forEach { manager.updateAppWidget(it, views) }
        scheduleNextTick(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TICK) {
            CalendarWidgets.refreshAll(context)
            scheduleNextTick(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    companion object {

        const val ACTION_TICK = "com.shoughi.calendar.widget.AGENDA_TICK"

        private const val TICK_REQUEST = 4202

        private val rowIds = listOf(
            R.id.widget_agenda_row1 to (R.id.widget_agenda_label1 to R.id.widget_agenda_text1),
            R.id.widget_agenda_row2 to (R.id.widget_agenda_label2 to R.id.widget_agenda_text2),
            R.id.widget_agenda_row3 to (R.id.widget_agenda_label3 to R.id.widget_agenda_text3),
            R.id.widget_agenda_row4 to (R.id.widget_agenda_label4 to R.id.widget_agenda_text4),
            R.id.widget_agenda_row5 to (R.id.widget_agenda_label5 to R.id.widget_agenda_text5)
        )

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShCalendarAgendaWidget::class.java))
            if (ids.isEmpty()) return
            val views = render(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        /** The next few things, read from the phone's own database at the moment of drawing. */
        internal fun render(context: Context): RemoteViews {
            val arabic = com.shoughi.calendar.LanguageSetting.isArabic(context)
            val views = RemoteViews(context.packageName, R.layout.widget_agenda)
            views.setTextViewText(
                R.id.widget_agenda_title,
                context.getString(R.string.widget_agenda_title)
            )
            val rows = AgendaWidgetContent.rows(
                entries = upcoming(context),
                today = LocalDate.now(ZoneId.systemDefault()),
                arabic = arabic,
                limit = rowIds.size
            )
            rowIds.forEachIndexed { index, (rowId, texts) ->
                val row = rows.getOrNull(index)
                if (row == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(texts.first, row.label)
                    views.setTextViewText(texts.second, row.title)
                }
            }
            val open = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.widget_agenda_root,
                PendingIntent.getActivity(
                    context,
                    0,
                    open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            return views
        }

        private fun upcoming(context: Context): List<Pair<java.time.LocalDateTime, String>> {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val database = CalendarDatabase.get(context)
            val repository = EventRepository(database.eventDao(), zone)
            val adjustment = HijriAdjustmentSetting.get(context)
            // A fortnight is more than five rows can hold on any ordinary week, and it keeps the
            // widget from showing an empty card because the next thing is nine days away.
            // A widget draws on the main thread, so the read is a blocking one with a timeout the
            // launcher can live with rather than a coroutine the drawing code cannot wait for.
            return kotlinx.coroutines.runBlocking {
                database.eventDao().all()
            }
                .map { repository.domainOf(it) }
                .flatMap { event ->
                    event.occurrences(today, today.plusDays(14), zone, adjustment)
                        .map { start -> start to event.title }
                }
                .sortedBy { it.first }
                .take(rowIds.size)
        }

        fun scheduleNextTick(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val trigger = DayWidgetBuilder.nextMidnightMillis(now)
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            val pending = PendingIntent.getBroadcast(
                context,
                TICK_REQUEST,
                Intent(context, ShCalendarAgendaWidget::class.java).setAction(ACTION_TICK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }
    }
}
