package com.shoughi.calendar.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The app lock: off until he asks, and never on when the phone has nothing to ask with.
 *
 * The tests here are about the setting and the grace period. The confirmation itself is the phone's
 * own screen, which this suite cannot draw.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AppLockSettingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theLockIsOffUntilHeAsksForIt() {
        assertFalse(AppLockSetting.enabled(context))
        assertFalse(AppLockSetting.needsUnlock(context))
    }

    @Test
    fun unlockingKeepsItOpenForTheGracePeriod() {
        AppLockSetting.set(context, true)
        AppLockSetting.markUnlocked()
        // Straight after unlocking the app is open, whatever the phone can ask with.
        assertFalse(AppLockSetting.needsUnlock(context))
    }

    @Test
    fun theGracePeriodIsMinutesNotHours() {
        assertTrue(AppLockSetting.GRACE_MILLIS <= 5 * 60 * 1000L)
        assertTrue(AppLockSetting.GRACE_MILLIS >= 30 * 1000L)
    }

    @Test
    fun turningItOffLeavesTheAppOpen() {
        AppLockSetting.set(context, true)
        AppLockSetting.set(context, false)
        assertFalse(AppLockSetting.enabled(context))
        assertFalse(AppLockSetting.needsUnlock(context))
    }
}
