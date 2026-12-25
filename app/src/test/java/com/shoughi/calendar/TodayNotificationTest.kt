package com.shoughi.calendar

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.alarm.TodayNotification
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.TodayNotificationSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/**
 * The line in the shade: the first few events of the day with their times, the rest counted, and
 * nothing at all until he asks for it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TodayNotificationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // The digits are one switch for the whole app, and another test in the same run may have moved
    // it: this test says which one it expects rather than inheriting whatever ran before it.
    @org.junit.Before
    fun arabicDigits() {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
    }

    private fun event(id: Long, hour: Int, minute: Int, title: String, allDay: Boolean = false) =
        EventRef(
            id = id,
            title = title,
            start = LocalDateTime.of(2026, 12, 25, hour, minute),
            allDay = allDay
        )

    @Test
    fun itIsOffUntilHeAsksForIt() {
        assertFalse(TodayNotificationSetting.enabled(context))
        TodayNotificationSetting.setEnabled(context, true)
        assertTrue(TodayNotificationSetting.enabled(context))
        TodayNotificationSetting.setEnabled(context, false)
        assertFalse(TodayNotificationSetting.enabled(context))
    }

    @Test
    fun eachEventIsItsTimeAndItsName() {
        val lines = TodayNotification.lines(
            listOf(event(1, 9, 0, "مراجعة"), event(2, 14, 30, "دكتور")),
            arabic = true
        )
        assertEquals(listOf("٩:٠٠ ص مراجعة", "٢:٣٠ م دكتور"), lines)
    }

    @Test
    fun theDayIsReadInOrderWhicheverOrderItArrivesIn() {
        val lines = TodayNotification.lines(
            listOf(event(2, 16, 0, "ب"), event(1, 8, 0, "أ")),
            arabic = true
        )
        assertEquals("أ", lines[0].substringAfterLast(" "))
        assertEquals("ب", lines[1].substringAfterLast(" "))
    }

    @Test
    fun everythingPastTheThirdIsCountedNotDropped() {
        val events = (1..5).map { event(it.toLong(), 8 + it, 0, "موعد $it") }
        val lines = TodayNotification.lines(events, arabic = true)
        assertEquals(TodayNotification.SHOWN + 1, lines.size)
        assertEquals("+٢", lines.last())
    }

    @Test
    fun anAllDayEventHasNoTimeInFrontOfIt() {
        val lines = TodayNotification.lines(listOf(event(1, 0, 0, "عطلة", allDay = true)), arabic = true)
        assertEquals(listOf("عطلة"), lines)
    }

    @Test
    fun englishWritesWesternDigits() {
        val lines = TodayNotification.lines(listOf(event(1, 9, 0, "Review")), arabic = false)
        assertEquals(listOf("9:00 AM Review"), lines)
    }

    @Test
    fun theLockScreenIsOnUntilHeHidesIt() {
        // Android gives an app no widget for a locked phone any more, so the line's words on the
        // lock screen are the whole of what this can be, and they are his to switch off.
        assertTrue(TodayNotificationSetting.onLockScreen(context))
        TodayNotificationSetting.setOnLockScreen(context, false)
        assertFalse(TodayNotificationSetting.onLockScreen(context))
        TodayNotificationSetting.setOnLockScreen(context, true)
        assertTrue(TodayNotificationSetting.onLockScreen(context))
    }

    @Test
    fun theNotificationIsPublicOnTheLockScreenAndPrivateWithout() {
        assertEquals(
            android.app.Notification.VISIBILITY_PUBLIC,
            TodayNotification.visibility(lockScreen = true)
        )
        assertEquals(
            android.app.Notification.VISIBILITY_PRIVATE,
            TodayNotification.visibility(lockScreen = false)
        )
    }
}
