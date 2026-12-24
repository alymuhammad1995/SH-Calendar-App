package com.shoughi.calendar

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.alarm.ReminderReceiver
import com.shoughi.calendar.alarm.ReminderScheduler
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * The first milestone on a real device: type the Arabic sentence, save it, see it on the right day,
 * and see a reminder notification arrive. Every date here comes from the device clock, never a constant.
 */
@RunWith(AndroidJUnit4::class)
class QuickAddEndToEndTest {

    @Before
    fun grantNotifications() = NotificationGrant.ensure()

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private fun shell(command: String) {
        instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).readBytes()
        }
    }

    private fun clearNotifications() {
        androidx.core.app.NotificationManagerCompat
            .from(InstrumentationRegistry.getInstrumentation().targetContext).cancelAll()
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("cmd statusbar collapse").close()
        }
        Thread.sleep(1200)
    }

    private fun saveScreenshot(bitmap: Bitmap, name: String) {
        clearNotifications()
        val dir = File(context.getExternalFilesDir(null), "evidence").apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun arabicSentenceSavesOnTheRightDayAndTheReminderFires() {
        // The device clock decides what "بكرة" means. On the CI emulator it is UTC real time.
        val deviceToday = LocalDate.now()
        val expectedDay = deviceToday.plusDays(1)

        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ٥ العصر دكتور")
        compose.awaitStill()
        compose.shootDevice("quick-add-device.png")
        compose.onNodeWithTag("save-event").performClick()

        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("دكتور").fetchSemanticsNodes().isNotEmpty()
        }
        // It has to be there; whether it is the row on screen depends on how many events that day
        // already holds, which is other tests' business.
        compose.onNodeWithText("دكتور").assertExists()
        // The saved event moved the view to tomorrow, whatever today is on this device.
        compose.onNodeWithTag("selected-date-$expectedDay").assertExists()
        compose.waitForIdle()
        saveScreenshot(instrumentation.uiAutomation.takeScreenshot(), "month-after-save.png")

        // A reminder a few seconds ahead, so a real alarm fires and a real notification lands.
        ReminderReceiver.ensureChannel(context)
        // The event is at five in the afternoon; the alarm fires now. The body must carry the
        // event's time, not the moment the alarm happened to fire.
        val eventStart = java.time.LocalDate.now().atTime(17, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        ReminderScheduler(context).schedule(9090L, 0, "دكتور", eventStart, System.currentTimeMillis() + 2_000)
        val manager = context.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + 40_000
        var fired = false
        while (System.currentTimeMillis() < deadline) {
            if (manager.activeNotifications.any { it.id == 9090 }) { fired = true; break }
            Thread.sleep(1_000)
        }
        assertTrue("the reminder alarm never produced a notification", fired)
        val posted = manager.activeNotifications.first { it.id == 9090 }
        val text = posted.notification.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString() ?: ""
        val title = posted.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString() ?: ""
        val expectedClock = com.shoughi.calendar.domain.DateNames.clock(17, 0, arabic = true)
        assertTrue("notification title was \"$title\", expected the event name", title == "دكتور")
        // The body now carries the date as well as the hour ("١٤ رجب، ٥:٠٠ م"), so the assertion is
        // that the hour is in it rather than that it is the whole of it.
        assertTrue("notification body was \"$text\", expected the event time $expectedClock", text.contains(expectedClock))

        shell("cmd statusbar expand-notifications")
        Thread.sleep(2_000)
        saveScreenshot(instrumentation.uiAutomation.takeScreenshot(), "notification-shade.png")
        shell("cmd statusbar collapse")
    }
}
