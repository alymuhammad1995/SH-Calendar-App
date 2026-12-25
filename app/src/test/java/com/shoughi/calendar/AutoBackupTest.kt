package com.shoughi.calendar

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.alarm.AutoBackup
import com.shoughi.calendar.domain.AutoBackupSetting
import com.shoughi.calendar.domain.MorningSummaryTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * The daily backup: off until he asks, remembered once he does, and booked for three in the morning
 * rather than for a moment that has already gone by.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AutoBackupTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun theBackupIsOffUntilHeAsksForIt() {
        assertFalse(AutoBackupSetting.enabled(context))
        assertEquals(0L, AutoBackupSetting.lastRun(context))
    }

    @Test
    fun theSwitchAndTheLastRunAreRemembered() {
        AutoBackupSetting.setEnabled(context, true)
        AutoBackupSetting.markRun(context, 1_766_000_000_000L)
        assertTrue(AutoBackupSetting.enabled(context))
        assertEquals(1_766_000_000_000L, AutoBackupSetting.lastRun(context))
        AutoBackupSetting.setEnabled(context, false)
        assertFalse(AutoBackupSetting.enabled(context))
    }

    @Test
    fun itIsBookedForThreeInTheMorning() {
        assertEquals(LocalTime.of(3, 0), AutoBackup.AT)
    }

    @Test
    fun theNextRunIsTomorrowOnceThreeHasPassed() {
        val afterThree = LocalDateTime.of(2026, 12, 25, 9, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 26, 3, 0),
            MorningSummaryTime.next(AutoBackup.AT, afterThree)
        )
        val beforeThree = LocalDateTime.of(2026, 12, 25, 1, 15)
        assertEquals(
            LocalDateTime.of(2026, 12, 25, 3, 0),
            MorningSummaryTime.next(AutoBackup.AT, beforeThree)
        )
    }
}
