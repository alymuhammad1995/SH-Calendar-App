package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/** Month, week and day are reachable from the app itself, and each view is photographed on the device. */
@RunWith(AndroidJUnit4::class)
class CalendarNavigationInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun shoot(name: String) {
        compose.waitForIdle()
        androidx.core.app.NotificationManagerCompat
            .from(InstrumentationRegistry.getInstrumentation().targetContext).cancelAll()
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("cmd statusbar collapse").close()
        }
        Thread.sleep(1200)
        val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun switchesBetweenMonthWeekAndDay() {
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").assertIsDisplayed()
        shoot("view-month.png")

        compose.onNodeWithTag("view-tab-1").scrollToIfPossible().performClick()
        await("week-screen")
        shoot("view-week.png")

        compose.onNodeWithTag("view-tab-2").scrollToIfPossible().performClick()
        await("day-screen")
        shoot("view-day.png")

        compose.onNodeWithTag("view-tab-0").scrollToIfPossible().performClick()
        await("month-screen")
    }
}
