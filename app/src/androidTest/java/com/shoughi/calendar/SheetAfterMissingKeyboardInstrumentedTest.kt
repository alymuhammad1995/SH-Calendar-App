package com.shoughi.calendar

import android.app.Activity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A sheet still opens when the keyboard never arrives.
 *
 * This is the path that went wrong on two levels in a row: the emulator's keyboard service died at
 * boot, the quick add sheet asked for the keyboard and never got it, and the next sheet - settings -
 * then never appeared at all. Its window was added, its content began composing, and nothing was ever
 * laid out: the screen stayed empty for the whole thirty-second wait while the app sat idle, and the
 * theme test in the same run captured two windows at once. An app that stops drawing because a
 * keyboard animation never finished is a freeze a person can hit when their keyboard restarts.
 *
 * The keyboard is taken away here rather than waited for, so the path is walked every run instead of
 * once in five: the test proves its own premise (the keyboard really never came up) before it asks
 * for the sheet, and then asserts the sheet is there and that the app still answers taps.
 */
@RunWith(AndroidJUnit4::class)
class SheetAfterMissingKeyboardInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun shell(command: String): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return FileInputStream(descriptor.fileDescriptor).use {
            it.readBytes().toString(Charsets.UTF_8)
        }
    }

    /** The keyboard the phone would use, or an empty string when it has none to take away. */
    private fun currentIme(): String {
        val fromSettings = shell("settings get secure default_input_method").trim()
        if (fromSettings.isNotEmpty() && fromSettings != "null") return fromSettings
        return shell("ime list -s").lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
    }

    private var takenAway: String = ""

    private fun imeHeight(activity: Activity): Int =
        ViewCompat.getRootWindowInsets(activity.window.decorView)
            ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0

    private fun keyboardIsUp(): Boolean {
        val decor = compose.activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(decor) ?: return false
        return insets.isVisible(WindowInsetsCompat.Type.ime()) && imeHeight(compose.activity) > 0
    }

    /** Waits a moment for a keyboard that would come up, so "it never arrived" is not just impatience. */
    private fun keyboardStayedAway(graceMs: Long = 4_000): Boolean {
        val deadline = System.currentTimeMillis() + graceMs
        while (System.currentTimeMillis() < deadline) {
            if (keyboardIsUp()) return false
            Thread.sleep(100)
        }
        return true
    }

    @Before
    fun takeTheKeyboardAway() {
        val ime = currentIme()
        assumeTrue("this device reports no keyboard to take away", ime.isNotEmpty())
        val output = shell("ime disable $ime")
        takenAway = ime
        assumeTrue(
            "the device refused to disable its keyboard: " + output.trim(),
            !output.contains("Unknown input method") && !output.contains("Error")
        )
    }

    @After
    fun giveItBack() {
        if (takenAway.isEmpty()) return
        shell("ime enable $takenAway")
        shell("ime set $takenAway")
    }

    @Test
    fun theSettingsSheetOpensWhenTheKeyboardNeverArrives() {
        compose.awaitTag("month-screen")

        // A sentence through the quick add sheet: this is the step that asks for the keyboard and, on
        // the runs that went wrong, never got it.
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.awaitTag("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ٩ الصبح مراجعة")
        compose.awaitStill()
        assertTrue(
            "the keyboard came up even though it was taken away, so this proves nothing",
            keyboardStayedAway()
        )
        compose.onNodeWithTag("save-event").performClick()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }

        // The sheet that used to disappear. It has to be there, and quickly: a sheet that arrives
        // after half a minute is a freeze with good manners.
        compose.onNodeWithTag("open-settings").performClick()
        compose.awaitTag("row-theme", 10_000)

        // And the app still answers: a row opens its page, and back comes home.
        compose.onNodeWithTag("row-month-display").performClick()
        compose.awaitTag("density-COMPACT", 10_000)
        compose.onNodeWithTag("density-COMPACT").scrollToIfPossible().performClick()
        compose.awaitTag("row-month-display", 10_000)
        compose.backToPreviousScreen()
        compose.awaitTag("month-screen", 10_000)
        assertEquals(
            "the keyboard came back on its own mid-test, so the path was not the one under test",
            0,
            imeHeight(compose.activity)
        )
    }
}
