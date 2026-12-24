package com.shoughi.calendar

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.data.CalendarDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A backup restores exactly what was there when it was taken and nothing else: an event added after
 * the backup is gone afterwards, and the one that was in it comes back. Nothing is duplicated.
 */
@RunWith(AndroidJUnit4::class)
class BackupRestoreInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /**
     * Every test starts from an empty calendar.
     *
     * These two tests count what search finds, and the suite runs on one install, so an event another
     * test left behind turned "one" into two and failed a backup that was fine.
     */
    @Before
    fun startFromAnEmptyCalendar() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        runBlocking { CalendarDatabase.get(context).eventDao().deleteAll() }
    }

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun addEvent(sentence: String) {
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.awaitTag("quick-add-field", 10000)
        compose.saveQuickAdd(sentence)
    }

    private fun openSettings() {
        compose.onNodeWithTag("open-settings").performClick()
        // Waited for as present, not as displayed: the backup rows sit below the fold on this screen,
        // and asking for "displayed" here fails a row that is merely off-screen and perfectly tappable
        // once it has been scrolled to.
        compose.awaitTag("backup-now", 10000, mustBeDisplayed = false)
    }

    /**
     * Taps a row in the settings sheet.
     *
     * The sheet scrolls, and a tap aimed at a row below the fold lands on whatever is drawn there
     * instead, which looks exactly like a button that does nothing: the old status line stays on
     * screen and the wait times out.
     */
    private fun tapRow(tag: String) {
        compose.awaitTag(tag, 10000, mustBeDisplayed = false)
        compose.onNodeWithTag(tag).scrollToIfPossible()
        compose.awaitTag(tag, 5000)
        compose.onNodeWithTag(tag).performClick()
    }

    /**
     * The status line the backup or the restore writes. A restore rewrites every event and re-arms
     * its reminders, so it gets longer than a screen change does on an emulator.
     */
    private fun awaitStatus(fragment: String, timeoutMs: Long = 60_000) {
        compose.waitUntil(timeoutMs) {
            compose.onAllNodesWithTag("backup-status").fetchSemanticsNodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)
                    ?.joinToString("") { it.text }?.contains(fragment) == true
            }
        }
    }

    /**
     * Opens search once and waits inside it until the count is what the caller wants.
     *
     * Navigating in and out for every poll made this the slowest and flakiest step in the suite: each
     * look was a full round trip through the search screen, and a slow query on an emulator ran out
     * of the outer wait before it had been given a fair chance.
     */
    private fun searchCount(query: String, until: (Int) -> Boolean = { true }): Int {
        compose.onNodeWithTag("open-search").performClick()
        await("search-screen")
        compose.onNodeWithTag("search-field").performTextInput(query)
        val deadline = System.currentTimeMillis() + 20_000
        var count = 0
        while (System.currentTimeMillis() < deadline) {
            compose.waitForIdle()
            count = compose.onAllNodesWithTag("search-result").fetchSemanticsNodes().size
            if (until(count)) break
            Thread.sleep(250)
        }
        compose.onNodeWithTag("search-back").performClick()
        compose.awaitTag("month-screen", 10000)
        return count
    }

    @Test
    fun aBackupRestoresWhatWasThereAndNothingElse() {
        await("month-screen")
        addEvent("اليوم ٩ الصبح تمرين")
        assertEquals("the event should be found by search", 1, searchCount("تمرين") { it == 1 })

        openSettings()
        tapRow("backup-now")
        awaitStatus("تم حفظ")
        compose.backToPreviousScreen()
        await("month-screen")

        addEvent("اليوم ١١ الصبح سباحة")
        assertEquals("the second event should be found by search", 1, searchCount("سباحة") { it == 1 })

        openSettings()
        tapRow("restore-now")
        awaitStatus("تمت الاستعادة")
        compose.backToPreviousScreen()
        await("month-screen")

        assertEquals("the event should be found by search", 1, searchCount("تمرين") { it == 1 })
        assertTrue("the event added after the backup should be gone", searchCount("سباحة") == 0)
    }

    /**
     * A restore has to bring back the things that are easy to lose on the way through a file: the
     * place, and the absence of a note. Reading a JSON null as text put the four letters "null" in
     * every empty note, and the calendar's own default reminder was not in the file at all, so a
     * restore quietly reset it. Both are checked here from the screen, not from the file.
     */
    @Test
    fun aRestoreKeepsThePlaceAndPutsNoNullsInTheEvents() {
        await("month-screen")
        addEvent("بكرة ١٠ الصبح تدريب في نادي النيل")
        assertEquals("the event should be found by search", 1, searchCount("نادي النيل") { it == 1 })

        openSettings()
        tapRow("backup-now")
        awaitStatus("تم حفظ")
        compose.backToPreviousScreen()
        await("month-screen")

        addEvent("اليوم ١١ الصبح سباحة")
        assertEquals("the second event should be found by search", 1, searchCount("سباحة") { it == 1 })

        openSettings()
        tapRow("restore-now")
        awaitStatus("تمت الاستعادة")
        compose.backToPreviousScreen()
        await("month-screen")

        assertEquals("the event should be found by search", 1, searchCount("نادي النيل") { it == 1 })
        assertTrue("the place should have survived the restore", searchCount("نادي النيل") == 1)
        assertTrue("the event added after the backup should be gone", searchCount("سباحة") == 0)
        assertTrue(
            "a restore must not leave the word null in an event's note or place",
            searchCount("null") == 0
        )
    }
}
