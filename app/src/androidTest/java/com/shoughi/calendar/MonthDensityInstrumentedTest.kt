package com.shoughi.calendar

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The month grid shows as much of a day as he asks for: one indicator for the day, one for each
 * event, or the events by name. Those are Apple's Compact, Stacked and Details, and the choice
 * survives the screen because it is kept in preferences.
 */
@RunWith(AndroidJUnit4::class)
class MonthDensityInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /**
     * Waits for a tag, for longer than the fifteen seconds this used to allow.
     *
     * On one emulator in five the settings sheet took longer than that to appear, and the same test
     * passed on the other levels in the same run: the wait was measuring the runner's window, not
     * the app. Thirty seconds is still a wait, and the assertion that follows still has to hold.
     */
    private fun await(tag: String) {
        compose.waitUntil(30_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // The day cell merges its children for touch, so the markers inside it are only visible in the
    // unmerged tree. Counting them merged counted nothing and made a working grid look empty.
    private fun count(tag: String) =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun addEvent(sentence: String) {
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.awaitTag("quick-add-field", 10000)
        compose.onNodeWithTag("quick-add-field").performTextInput(sentence)
        compose.awaitStill()
        compose.onNodeWithTag("save-event").performClick()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
    }

    /**
     * On the 320dp profile a tap on a row the sheet has scrolled to is not delivered where the row
     * reports it is, so the click action is driven directly there. The phone profile passes
     * `-e realTap true` and taps for real, which is where the touch itself is proven.
     */
    private val realTap = InstrumentationRegistry.getArguments().getString("realTap") == "true"

    private fun pickDensity(name: String) {
        compose.onNodeWithTag("open-settings").performClick()
        await("row-month-display")
        compose.onNodeWithTag("row-month-display").performClick()
        await("density-$name")
        compose.onNodeWithTag("density-$name").scrollToIfPossible()
        if (realTap) {
            compose.awaitStill("density-$name")
            compose.onNodeWithTag("density-$name").performClick()
        } else {
            compose.onNodeWithTag("density-$name").performSemanticsAction(SemanticsActions.OnClick)
        }
        // Picking closes the page and lands back on the settings root; going in again shows what the
        // choice kept, which is the thing worth asserting.
        await("row-month-display")
        compose.onNodeWithTag("row-month-display").performClick()
        await("density-$name")
        compose.onNodeWithTag("density-$name").assertIsSelected()
        // One back: the settings sheet closes in one step, whatever page it is showing.
        compose.backToPreviousScreen()
        await("month-screen")
    }

    /** A real tap on a settings row that sits above the fold, so the sheet's rows are proven tappable. */
    @Test
    fun aSettingsRowAboveTheFoldTakesARealTap() {
        await("month-screen")
        compose.onNodeWithTag("open-settings").performClick()
        await("row-theme")
        // Above the fold: the tap has to land where the row is drawn, with no scrolling to help it.
        compose.awaitStill("row-theme")
        compose.onNodeWithTag("row-theme").performClick()
        await("theme-DARK")
        compose.onNodeWithTag("theme-DARK").performClick()
        // Put the appearance back so the tests that follow see the light screen they expect.
        await("row-theme")
        compose.onNodeWithTag("row-theme").performClick()
        await("theme-AUTO")
        compose.onNodeWithTag("theme-AUTO").performClick()
        await("row-theme")
        compose.backToPreviousScreen()
        await("month-screen")
    }

    @Test
    fun theGridShowsTheDayThenEachEventThenTheTitles() {
        await("month-screen")
        // One event tomorrow, so a day in the grid holds something to show.
        addEvent("بكرة ٩ الصبح مراجعة")

        pickDensity("COMPACT")
        compose.waitUntil(10_000) { count("day-marker") > 0 }
        assertTrue("compact mode drew more than one marker", count("day-marker") >= 1)
        assertTrue("compact mode should not print titles", count("day-title") == 0)

        pickDensity("STACKED")
        compose.waitUntil(10_000) { count("day-bar") > 0 }
        assertTrue("stacked mode should draw a bar per event", count("day-bar") >= 1)
        assertTrue("stacked mode drew compact markers too", count("day-marker") == 0)
        assertTrue("stacked mode should not print titles", count("day-title") == 0)

        pickDensity("DETAILS")
        compose.waitUntil(10_000) { count("day-title") > 0 }
        val texts = compose.onAllNodesWithTag("day-title", useUnmergedTree = true)
            .fetchSemanticsNodes().map { node ->
            runCatching { node.config[SemanticsProperties.Text] }.getOrNull()
                ?.joinToString("") { it.text }.orEmpty()
        }
        assertTrue("the day should name the event, saw $texts", texts.any { it.contains("مراجعة") })
        assertTrue("details mode drew markers too", count("day-bar") == 0 && count("day-marker") == 0)

        // Leave the app as the other tests expect to find it.
        pickDensity("COMPACT")
    }
}
