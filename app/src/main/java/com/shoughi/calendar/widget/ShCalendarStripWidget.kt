package com.shoughi.calendar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context

/**
 * The one-line date strip of the published app: the weekday and the date, in the primary calendar.
 * It is redrawn by the same midnight tick as the other date widgets, and whenever the primary
 * calendar or the sighting adjustment changes.
 */
class ShCalendarStripWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = PublishedStrip.render(context, PublishedStrip.textFor(context))
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShCalendarStripWidget::class.java))
            if (ids.isEmpty()) return
            val views = PublishedStrip.render(context, PublishedStrip.textFor(context))
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}
