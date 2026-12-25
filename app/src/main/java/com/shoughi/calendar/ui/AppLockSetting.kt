package com.shoughi.calendar.ui

import android.app.KeyguardManager
import android.content.Context

/**
 * The lock on the app: the phone's own way of proving it is him, whether that is a fingerprint, a
 * face, a PIN, a pattern or a password. The app never keeps a secret of its own, because a calendar
 * app with its own password is one more password, and the phone already has a better one.
 */
object AppLockSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "app-lock"

    /** How long the app stays open after he unlocks it before it asks again. */
    const val GRACE_MILLIS = 2 * 60 * 1000L

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        if (on) unlockedAt = System.currentTimeMillis()
    }

    /** True when the phone has something to lock with. Without one, the app never locks him out. */
    fun available(context: Context): Boolean {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguard?.isDeviceSecure == true
    }

    /** When he last proved it was him. In memory only: a fresh process is a fresh lock. */
    @Volatile
    private var unlockedAt: Long = 0L

    fun markUnlocked() {
        unlockedAt = System.currentTimeMillis()
    }

    fun needsUnlock(context: Context): Boolean =
        enabled(context) && available(context) &&
            System.currentTimeMillis() - unlockedAt > GRACE_MILLIS
}
