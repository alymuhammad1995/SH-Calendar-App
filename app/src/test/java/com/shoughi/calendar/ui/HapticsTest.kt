package com.shoughi.calendar.ui

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The three taps have to be three different taps, and the switch has to silence all of them. Nothing
 * here can prove how they feel in his hand; it proves the app asks for the right kind of tap.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HapticsTest {

    private val recorded = mutableListOf<Int>()

    private fun haptics(enabled: Boolean = true) = Haptics(
        enabled = { enabled },
        perform = { recorded += it }
    )

    @Test
    fun savingAsksForTheConfirmTap() {
        haptics().saved()
        assertEquals(listOf(HapticFeedbackConstants.CONFIRM), recorded)
    }

    @Test
    fun deletingAsksForSomethingHeavierThanSaving() {
        haptics().deleted()
        assertEquals(listOf(HapticFeedbackConstants.REJECT), recorded)
        assertTrue(HapticFeedbackConstants.REJECT != HapticFeedbackConstants.CONFIRM)
    }

    @Test
    fun movingBetweenDaysIsTheQuietestOfTheThree() {
        haptics().moved()
        assertEquals(listOf(HapticFeedbackConstants.CLOCK_TICK), recorded)
    }

    @Test
    fun theSwitchSilencesAllThree() {
        val off = haptics(enabled = false)
        off.saved()
        off.deleted()
        off.moved()
        assertTrue(recorded.isEmpty())
    }

    @Test
    @Config(sdk = [29])
    fun beforeAndroidElevenItFallsBackToTheLongPress() {
        haptics().saved()
        haptics().deleted()
        assertEquals(
            listOf(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.LONG_PRESS),
            recorded
        )
    }

    @Test
    fun theSwitchStartsOnAndStaysWhereHePutIt() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertTrue("a calendar he uses all day is where a tap helps", HapticsSetting.enabled(context))
        HapticsSetting.setEnabled(context, false)
        assertFalse(HapticsSetting.enabled(context))
        HapticsSetting.setEnabled(context, true)
        assertTrue(HapticsSetting.enabled(context))
        // Android 11 and later is where CONFIRM and REJECT exist at all.
        assertTrue(Build.VERSION.SDK_INT >= 30)
    }
}
