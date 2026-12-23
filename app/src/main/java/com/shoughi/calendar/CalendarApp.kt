package com.shoughi.calendar

import android.app.Application
import com.shoughi.calendar.alarm.ReminderReceiver
import com.shoughi.calendar.ui.theme.ThemeSettings

class CalendarApp : Application() {

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(LocaleSupport.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        ReminderReceiver.ensureChannel(this)
        ThemeSettings.load(this)
    }
}
