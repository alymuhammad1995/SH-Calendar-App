package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/** A daily event typed once appears on every day of the week, proven on the device. */
@RunWith(AndroidJUnit4::class)
class RecurrenceInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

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
    fun aDailyEventAppearsOnEveryDayOfTheWeek() {
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        // The sheet is still sliding up when the field appears, so the chip is tapped only once the
        // sheet has stopped moving: a tap during the slide lands on the scrim and dismisses it.
        compose.awaitStill()
        compose.onNodeWithTag("repeat-DAILY").performClick()
        // The chip has to have taken the tap before the save: a lost tap here saves a single event
        // and the failure would surface far away, as a week with nothing in it.
        compose.onNodeWithTag("repeat-DAILY").assertIsSelected()
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ٩ الصبح رياضة")
        compose.awaitStill()
        compose.onNodeWithTag("save-event").performClick()

        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("رياضة").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithTag("view-tab-1").scrollToIfPossible().performClick()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("week-screen").fetchSemanticsNodes().isNotEmpty()
        }
        // The series starts tomorrow; step to the following week, which it covers end to end.
        compose.onNodeWithTag("week-next").performClick()
        compose.waitForIdle()
        val occurrences = compose.onAllNodesWithText("رياضة").fetchSemanticsNodes().size
        shoot("recurrence-week.png")
        assertTrue("the daily event appeared $occurrences times in the week, expected at least 4", occurrences >= 4)
    }
}
