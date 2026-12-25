package com.shoughi.calendar.widget

import android.content.Context

/**
 * The one call that redraws every widget. A setting that changes what a widget says has to go
 * through here, so no widget can be left showing yesterday's answer.
 */
object CalendarWidgets {

    fun refreshAll(context: Context) {
        // A widget can be redrawn with the app closed, so it reads the digits setting itself.
        com.shoughi.calendar.DigitsSetting.apply(context)
        OldWidgetSupport.refresh(context)
        ShCalendarWidget.updateAll(context)
        ShCalendarMonthWidget.updateAll(context)
        ShCalendarDayWidget.updateAll(context)
        ShCalendarStripWidget.updateAll(context)
        ShCalendarAgendaWidget.updateAll(context)
    }
}
