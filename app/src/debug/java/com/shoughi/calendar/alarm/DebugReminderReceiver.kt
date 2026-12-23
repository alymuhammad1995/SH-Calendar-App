package com.shoughi.calendar.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug builds only: lets the CI script fire a real reminder through the app's own receiver
 * so the notification can be photographed on the emulator.
 */
class DebugReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderReceiver().onReceive(context, intent)
    }
}
