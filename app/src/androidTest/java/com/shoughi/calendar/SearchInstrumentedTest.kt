package com.shoughi.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Search finds an event by its title, opens the day it is on, and says so when nothing matches. */
@RunWith(AndroidJUnit4::class)
class SearchInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun shoot(name: String) {
        compose.waitForIdle()
        val bitmap: android.graphics.Bitmap =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                compose.onRoot().captureToImage().asAndroidBitmap()
            } else {
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            }
        val dir = java.io.File(
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        java.io.FileOutputStream(java.io.File(dir, name)).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    @Test
    fun searchingForATitleFindsItAndOpensItsDay() {
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.saveQuickAdd("بكرة ٩ الصبح تمرين")

        compose.onNodeWithTag("open-search").performClick()
        await("search-screen")
        compose.onNodeWithTag("search-field").performTextInput("تمرين")
        compose.waitForIdle()
        // The photograph comes before the assertion, so a failure still leaves the screen behind.
        shoot("search-results.png")
        runCatching {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("search-result").fetchSemanticsNodes().isNotEmpty()
            }
        }.onFailure { failure ->
            val results = compose.onAllNodesWithTag("search-result").fetchSemanticsNodes().size
            val emptyState = compose.onAllNodesWithTag("search-empty").fetchSemanticsNodes().size
            throw AssertionError(
                "search for تمرين found $results results and $emptyState empty states; " +
                    "the event was made a moment earlier and should have been found",
                failure
            )
        }

        // The result opens the day the event is on.
        compose.onAllNodesWithTag("search-result").onFirst().performClick()
        await("day-screen")
    }

    @Test
    fun anEventIsFoundByItsPlaceToo() {
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.saveQuickAdd("بكرة ١٠ الصبح تدريب في نادي النيل")

        compose.onNodeWithTag("open-search").performClick()
        await("search-screen")
        // The place, not the title: this is how people look for an event they cannot name.
        compose.onNodeWithTag("search-field").performTextInput("نادي النيل")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("search-result").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "an event should be findable by its place",
            compose.onAllNodesWithTag("search-result").fetchSemanticsNodes().isNotEmpty()
        )
        shoot("search-by-place.png")
    }

    @Test
    fun aQueryThatMatchesNothingSaysSo() {
        await("month-screen")
        compose.onNodeWithTag("open-search").performClick()
        await("search-screen")
        compose.onNodeWithTag("search-field").performTextInput("ززز")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("search-empty").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "an empty result should say so rather than showing a blank list",
            compose.onAllNodesWithTag("search-empty").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
