package com.shoughi.calendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.data.CalendarDatabase
import com.shoughi.calendar.data.EventRepository
import com.shoughi.calendar.domain.RecurrenceExpander
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The home screen widget: today's date, the Hijri date under it, and the next few events. The phone
 * asks for it every half hour and the app refreshes it whenever an event changes.
 */
class ShCalendarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val views = buildViews(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShCalendarWidget::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.Default).launch {
                val views = buildViews(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }

        internal suspend fun buildViews(context: Context): RemoteViews =
            render(context, contentFor(context))

        /** What the widget should say right now, read from the phone's own database. */
        internal suspend fun contentFor(context: Context): WidgetContent = withContext(Dispatchers.IO) {
            val zone = ZoneId.systemDefault()
            val now = LocalDateTime.now(zone)
            val today = now.toLocalDate()
            val database = CalendarDatabase.get(context)
            val repository = EventRepository(database.eventDao(), zone)
            val calendars = database.calendarDao().all()
            val events = database.eventDao().all().flatMap { row ->
                val event = repository.domainOf(row)
                val color = calendars.firstOrNull { it.id == event.calendarId }?.colorArgb ?: DEFAULT_COLOR
                RecurrenceExpander.occurrences(
                    start = event.start,
                    recurrence = event.recurrence,
                    exceptions = event.exceptions,
                    from = today.minusDays(1),
                    to = today.plusDays(2),
                    until = event.until,
                    basis = event.recurrenceBasis,
                    hijriAdjustment = com.shoughi.calendar.ui.HijriAdjustmentSetting.get(context)
                ).map { start ->
                    WidgetEvent(
                        start = start,
                        end = start.plusMinutes(event.durationMinutes.toLong()),
                        title = event.title,
                        colorArgb = (color as? Number)?.toLong() ?: DEFAULT_COLOR.toLong()
                    )
                }
            }
            WidgetBuilder.build(
                today = today,
                now = now.toLocalTime(),
                events = events,
                // The widget reads the app's own language, like every screen: an app set to English
                // does not get an Arabic widget on the home screen.
                arabic = com.shoughi.calendar.LanguageSetting.isArabic(context),
                tomorrowWord = com.shoughi.calendar.LocaleSupport.wrap(context)
                    .getString(com.shoughi.calendar.R.string.date_tomorrow),
                emptyWord = com.shoughi.calendar.LocaleSupport.wrap(context)
                    .getString(com.shoughi.calendar.R.string.widget_empty),
                hijriAdjustment = com.shoughi.calendar.ui.HijriAdjustmentSetting.get(context),
                primaryCalendar = com.shoughi.calendar.ui.PrimaryCalendarSetting.get(context)
            )
        }

        /** How it is drawn: plain RemoteViews, so a test can inflate and photograph it. */
        internal fun render(context: Context, content: WidgetContent): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            views.setTextViewText(R.id.widget_header, content.header)
            views.setTextViewText(R.id.widget_hijri, content.hijri)
            views.removeAllViews(R.id.widget_lines)
            content.lines.forEach { line ->
                val row = RemoteViews(context.packageName, R.layout.widget_line)
                row.setTextViewText(R.id.widget_line_title, line.title)
                row.setTextViewText(
                    R.id.widget_line_time,
                    if (line.dayPrefix.isBlank()) line.time else line.dayPrefix + " · " + line.time
                )
                row.setInt(R.id.widget_line_bar, "setBackgroundColor", line.colorArgb.toInt())
                views.addView(R.id.widget_lines, row)
            }
            views.setViewVisibility(R.id.widget_empty, if (content.lines.isEmpty()) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.widget_empty, content.emptyText)

            val open = Intent(context, MainActivity::class.java)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0, open, flags))
            return views
        }

        private const val DEFAULT_COLOR = 0xFF0F766E.toInt()
    }
}
