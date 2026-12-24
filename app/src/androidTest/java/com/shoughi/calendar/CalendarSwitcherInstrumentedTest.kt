package com.shoughi.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.data.CalendarDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A calendar can be hidden and shown again, and its events follow: they leave the screen while it is
 * off and come back untouched when it is on.
 */
@RunWith(AndroidJUnit4::class)
class CalendarSwitcherInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun eventsNamed(title: String) = compose.onAllNodesWithText(title).fetchSemanticsNodes().size

    @Test
    fun hidingACalendarHidesItsEventsAndShowingItBringsThemBack() {
        compose.shootDevice("calendars-device.png")
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.awaitTag("quick-add-field", 10000)
        compose.saveQuickAdd("اليوم ٥ العصر تمرين")
        compose.waitUntil(15_000) { eventsNamed("تمرين") > 0 }

        compose.onNodeWithTag("open-calendars").performClick()
        compose.awaitTag("calendar-switch-1", 10000)
        compose.onNodeWithTag("calendar-switch-1").performClick()
        compose.backToPreviousScreen()
        compose.awaitTag("month-screen", 10000)
        compose.waitUntil(10_000) { eventsNamed("تمرين") == 0 }

        compose.onNodeWithTag("open-calendars").performClick()
        compose.awaitTag("calendar-switch-1", 10000)
        compose.onNodeWithTag("calendar-switch-1").performClick()
        compose.backToPreviousScreen()
        compose.waitUntil(10_000) { eventsNamed("تمرين") > 0 }
        assertTrue("the event came back", eventsNamed("تمرين") > 0)
    }

    @Test
    fun aSecondCalendarCanBeAddedWithItsOwnColour() {
        await("month-screen")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val calendars = CalendarDatabase.get(context).calendarDao()
        val before = runBlocking { calendars.all() }

        compose.onNodeWithTag("open-calendars").performClick()
        compose.awaitTag("add-calendar", 10000)
        compose.onNodeWithTag("add-calendar").performClick()

        // Counted in the database rather than looked for by name: the name is localised and the id
        // depends on what earlier tests left behind, and neither is what this test is about.
        var after = before
        compose.waitUntil(10_000) {
            after = runBlocking { calendars.all() }
            after.size == before.size + 1
        }
        val added = after.last()
        assertTrue("the new calendar has no name", added.name.isNotBlank())
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("calendar-color-${added.id}").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "the new calendar should be drawn with its own colour dot",
            compose.onAllNodesWithTag("calendar-color-${added.id}").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
