package com.shoughi.calendar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

/**
 * The month widget, drawn the way the published app draws it: the card with the month in red, a
 * letter over each column, the day numbers in ink, and today in a filled red circle.
 *
 * It is one widget rather than two, and which calendar it shows follows the same primary setting as
 * every screen, so switching to Hijri moves the widget with the rest of the app instead of leaving
 * a second month widget in the picker to keep in step.
 */
class ShCalendarMonthWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val content = PublishedMonthGrid.contentFor(context)
        ids.forEach { manager.updateAppWidget(it, PublishedMonthGrid.render(context, content, it)) }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShCalendarMonthWidget::class.java))
            if (ids.isEmpty()) return
            val content = PublishedMonthGrid.contentFor(context)
            ids.forEach { manager.updateAppWidget(it, PublishedMonthGrid.render(context, content, it)) }
        }

        /** Kept for the capture test: the widget as it would be drawn for one id. */
        internal fun renderForTest(context: Context, content: MonthGridContent, widgetId: Int = 0): RemoteViews =
            PublishedMonthGrid.render(context, content, widgetId)
    }
}
