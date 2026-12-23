package com.shoughi.calendar

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

/**
 * POST_NOTIFICATIONS became a runtime permission in API 33 and exact alarms need an app-op on 31+.
 * The reminder tests grant both themselves so they do not depend on the CI script having done it,
 * which is exactly how they failed once when they ran through the retry path.
 */
object NotificationGrant {

    fun ensure() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val pkg = instrumentation.targetContext.packageName
        listOf(
            "pm grant $pkg android.permission.POST_NOTIFICATIONS",
            "appops set $pkg POST_NOTIFICATION allow",
            "pm grant $pkg android.permission.SCHEDULE_EXACT_ALARM",
            "appops set $pkg SCHEDULE_EXACT_ALARM allow",
            "pm grant $pkg android.permission.WRITE_EXTERNAL_STORAGE"
        ).forEach { command ->
            runCatching {
                instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
                    ParcelFileDescriptor.AutoCloseInputStream(descriptor).readBytes()
                }
            }
        }
    }
}
