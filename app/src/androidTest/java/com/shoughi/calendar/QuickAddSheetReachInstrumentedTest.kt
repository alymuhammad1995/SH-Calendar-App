package com.shoughi.calendar

import android.app.Activity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.data.CalendarDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The quick add sheet keeps its buttons above the keyboard and outside the scroll, and every
 * sentence saved through it reaches the database.
 *
 * This exists because both broke at once and silently: the place and note fields made the sheet
 * taller than its own surface, the save button fell below the edge, and a tap aimed at it landed on
 * the scrim instead. The sheet closed and the sentence was thrown away, so the screen looked like a
 * successful save while nothing had been written. Nothing crashed and nothing logged.
 */
@RunWith(AndroidJUnit4::class)
class QuickAddSheetReachInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val dao get() = CalendarDatabase.get(context).eventDao()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun rows() = runBlocking { dao.all() }

    private fun openSheet(sentence: String) {
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("quick-add-field").performTextInput(sentence)
        // The sheet slides up and the keyboard slides in under it; tapping before both settle aims
        // at where the button used to be.
        compose.awaitStill()
    }

    /** The keyboard's height in pixels, waited for, because it animates in after the field is focused. */
    private fun keyboardHeight(activity: Activity): Int {
        val decor = activity.window.decorView
        // Twenty seconds, not ten: the keyboard is the system's, and on a loaded emulator it has
        // taken longer than ten to report its height while the same test passed on eight other
        // levels in the same run.
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            val bottom = ViewCompat.getRootWindowInsets(decor)
                ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
            if (bottom > 0) return bottom
            Thread.sleep(100)
        }
        return 0
    }

    @Test
    fun theSaveRowStaysAboveTheKeyboardAndOutsideTheScroll() {
        await("month-screen")
        val before = rows().size

        openSheet("بكرة ٩ الصبح مراجعة")
        val keyboard = keyboardHeight(compose.activity)
        assertTrue("the keyboard never came up, so this proves nothing", keyboard > 0)
        // The keyboard slides in and the sheet shrinks with it, so the geometry is read only after
        // both have stopped moving: a measurement taken mid-slide reads a sheet that is not the one
        // anyone uses, and it read the reminder row as 0.0px on Android 14 while the row itself was
        // merely still below a fold that was still moving.
        compose.awaitStill()
        val screen = compose.activity.window.decorView.height

        // A squeezed sheet passes a geometry check while being useless, so the parts are measured too:
        // a field or a button collapsed to a sliver is a broken sheet that still reports being on
        // screen. Forty dp is the smallest a control may be and stay a control.
        val density = compose.activity.resources.displayMetrics.density
        val smallest = 40f * density
        val field = compose.onNodeWithTag("quick-add-field").fetchSemanticsNode().boundsInRoot
        assertTrue("the sentence field is squeezed to ${field.height}px", field.height >= smallest)
        compose.onNodeWithTag("quick-add-location").assertIsDisplayed()
        compose.onNodeWithTag("quick-add-note").assertIsDisplayed()

        val save = compose.onNodeWithTag("save-event")
        save.assertIsDisplayed()
        assertTrue(
            "the save row is squeezed to ${save.fetchSemanticsNode().boundsInRoot.height}px",
            save.fetchSemanticsNode().boundsInRoot.height >= smallest
        )

        val bottom = save.fetchSemanticsNode().boundsInRoot.bottom
        assertTrue(
            "the save row sits behind the keyboard: it ends at $bottom, the keyboard starts at ${screen - keyboard}",
            bottom <= screen - keyboard
        )

        // The reminder row is whole, not cut through by the sheet's fold: a row that shows its tops
        // reads as a bug to anyone who is not looking for a scroll.
        val chip = compose.onNodeWithTag("reminder-0").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the reminder row is cut by the sheet's edge: it ends at ${chip.bottom}, the keyboard starts at ${screen - keyboard}",
            chip.bottom <= screen - keyboard
        )
        assertTrue("the reminder chip is squeezed to ${chip.height}px", chip.height >= 24f * density)

        // Scrolling the fields must leave the row where a thumb can reach it: still on screen and
        // still above the keyboard.
        compose.onNodeWithTag("quick-add-note").scrollToIfPossible()
        save.assertIsDisplayed()
        val afterScroll = save.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the save row ended up behind the keyboard after scrolling: it ends at ${afterScroll.bottom}, the keyboard starts at ${screen - keyboard}",
            afterScroll.bottom <= screen - keyboard
        )

        save.performClick()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
        compose.waitUntil(15_000) { rows().size == before + 1 }
        assertEquals("the sentence should have been written", before + 1, rows().size)
        assertTrue(
            "the saved event should be in the database",
            rows().any { it.title.contains("مراجعة") }
        )
    }

    @Test
    fun twoQuickAddsInARowBothReachTheDatabaseAndTheScreen() {
        await("month-screen")
        val before = rows().size

        openSheet("بكرة ٩ الصبح أول")
        compose.onNodeWithTag("save-event").performClick()
        compose.waitUntil(15_000) { rows().size == before + 1 }

        openSheet("بكرة ١١ الصبح ثاني")
        compose.onNodeWithTag("save-event").performClick()
        compose.waitUntil(15_000) { rows().size == before + 2 }

        assertEquals("both sentences should have been written", before + 2, rows().size)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("أول").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("ثاني").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
