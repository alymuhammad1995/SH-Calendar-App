package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.ui.PeriodAnchorKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * The year page and the agenda: the year shows twelve months and jumps into a month, the agenda
 * lists what is coming up. Both are photographed for the record.
 */
@RunWith(AndroidJUnit4::class)
class YearAndAgendaInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun anchor(tag: String): LocalDate =
        LocalDate.parse(compose.onNodeWithTag(tag).fetchSemanticsNode().config[PeriodAnchorKey])

    private fun shoot(name: String): File {
        compose.waitForIdle()
        androidx.core.app.NotificationManagerCompat
            .from(InstrumentationRegistry.getInstrumentation().targetContext).cancelAll()
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("cmd statusbar collapse").close()
        }
        Thread.sleep(1200)
        val bitmap: Bitmap = framebufferScreenshot()
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    /** Luminance of the pixel just inside the corner of a captured file: 0 black, 1 white. */
    private fun cornerLuminance(file: File): Double =
        cornerLuminance(android.graphics.BitmapFactory.decodeFile(file.absolutePath))

    /**
     * The day view draws the event block and its resize grip, and the block is big enough to aim at.
     *
     * The drag gesture itself is proven on the JVM, in DayColumnDragTest: a device test cannot hold,
     * because its synthetic touches carry the test's clock and nothing advances that clock while the
     * finger is supposed to be still.
     */
    @Test
    fun aWholeDayEventGetsItsOwnRowAboveTheHours() {
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.saveQuickAdd("بكرة كل اليوم مؤتمر")
        compose.onNodeWithTag("view-tab-2").scrollToIfPossible().performClick()
        await("day-screen")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("all-day-row", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "a whole-day event should have its own row above the hours",
            compose.onAllNodesWithTag("all-day-row", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        )
        // The day may hold other, timed events from earlier tests; what matters is that this one is
        // not among the timed blocks.
        val timedTitles = compose.onAllNodesWithTag("event-block").fetchSemanticsNodes().mapNotNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text }
        }
        assertTrue(
            "a whole-day event must not appear as a timed block, but one read: $timedTitles",
            timedTitles.none { it.contains("مؤتمر") }
        )
        shoot("day-all-day.png")
    }

    @Test
    fun todayCarriesACurrentTimeLine() {
        await("month-screen")
        compose.onNodeWithTag("view-tab-2").scrollToIfPossible().performClick()
        await("day-screen")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("now-line", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "today's day view has no current-time line",
            compose.onAllNodesWithTag("now-line", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        )
        shoot("day-now-line.png")
    }

    @Test
    fun theDayViewDrawsTheEventWithItsResizeGrip() {
        await("month-screen")
        // Its own event, on today, so the block is there whatever the tests before it left behind.
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.saveQuickAdd("اليوم ٩ الصبح تدريب")
        compose.onNodeWithTag("view-tab-2").scrollToIfPossible().performClick()
        await("day-screen")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("event-block").fetchSemanticsNodes().isNotEmpty()
        }
        val block = compose.onAllNodesWithTag("event-block").onFirst().fetchSemanticsNode()
        assertTrue("the event block had no height", block.size.height > 0)
        assertTrue(
            "the resize grip is not drawn inside the block",
            compose.onAllNodesWithTag("resize-grip", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        )
        shoot("day-block.png")
    }
    /**
     * The app follows the phone's theme. This asserts what the system is set to rather than forcing
     * a mode mid-test: the run-tests script switches the emulator to night mode and runs this test
     * again, so the same assertion produces the light captures in the main run and the dark ones in
     * the night run, and neither can pass while showing the other.
     */
    @Test
    fun everyScreenFollowsTheSystemTheme() {
        await("month-screen")
        // The expected mode comes from the runner, not from the app's own configuration: reading the
        // app's configuration would let this test pass on a phone where the night flag never arrived,
        // which is exactly the case it is meant to catch.
        val systemNight = (InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration.uiMode
            and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val night = InstrumentationRegistry.getArguments().getString("nightTheme")?.toBoolean() ?: systemNight
        assertTrue(
            "the runner asked for night=$night but the app was told night=$systemNight",
            night == systemNight
        )

        val month = shootComposition("theme-month.png")
        assertMatchesTheme("the month screen", month, night)

        compose.onNodeWithTag("view-tab-3").scrollToIfPossible().performClick()
        await("year-screen")
        val year = shootComposition("theme-year.png")
        assertMatchesTheme("the year page", year, night)

        compose.onNodeWithTag("view-tab-4").scrollToIfPossible().performClick()
        await("agenda-screen")
        val agenda = shootComposition("theme-agenda.png")
        assertMatchesTheme("the agenda", agenda, night)
    }

    private fun assertMatchesTheme(what: String, file: File, night: Boolean) {
        val luminance = cornerLuminance(file)
        if (night) {
            assertTrue("$what should be dark in night mode, its background is $luminance", luminance < 0.2)
        } else {
            assertTrue("$what should be light in day mode, its background is $luminance", luminance > 0.8)
        }
    }

    /**
     * Photographs the composition itself, which is the app whatever else is on the screen. PixelCopy
     * from a window only exists from API 26, so API 24 photographs the screen instead, after the
     * activity has been recreated and the composition is idle.
     */
    private fun shootComposition(name: String): File {
        compose.waitForIdle()
        val frame = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            compose.onRoot().captureToImage().asAndroidBitmap()
        } else {
            framebufferScreenshot()
        }
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    /** Luminance of the pixel just inside the corner of a bitmap: 0 black, 1 white. */
    private fun cornerLuminance(bitmap: Bitmap): Double {
        val pixel = bitmap.getPixel(2, 2)
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
    }

    @Test
    fun yearShowsTwelveMonthsAndTheAgendaListsWhatIsNext() {
        await("month-screen")

        // Something in the future, typed the way the user types it.
        val tomorrow = LocalDate.now().plusDays(1)
        compose.onNodeWithTag("add-event-fab").performClick()
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isNotEmpty()
        }
        compose.saveQuickAdd("بكرة ٥ العصر تمرين")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("month-screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Year: the year title is the current year, and a month tap lands in that month.
        compose.onNodeWithTag("view-tab-3").scrollToIfPossible().performClick()
        await("year-screen")
        val yearStart = anchor("year-title")
        assertEquals(LocalDate.of(LocalDate.now().year, 1, 1), yearStart)
        // No add button on the year page: it covered dates on a dense grid and there is no selected
        // day to add an event to.
        assertTrue(
            "the year page should not carry the add button",
            compose.onAllNodesWithTag("add-event-fab").fetchSemanticsNodes().isEmpty()
        )
        shoot("view-year.png")

        compose.onNodeWithTag("year-month-3").performClick()
        await("month-screen")
        assertEquals(LocalDate.of(LocalDate.now().year, 3, 1), anchor("month-title"))

        // Agenda: the event made above shows up in the coming days.
        compose.onNodeWithTag("view-tab-4").scrollToIfPossible().performClick()
        await("agenda-screen")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("agenda-screen").fetchSemanticsNodes().isNotEmpty() &&
                runCatching {
                    compose.onAllNodesWithTag("agenda-title").fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("تمرين").fetchSemanticsNodes().isNotEmpty()
        }
        // The row belongs to the event, not to the clock: the title is the line on top and the time
        // sits under it. Before this was fixed the time sat beside a title squeezed into a sliver at
        // the edge and two thirds of the card was empty.
        // The capture is taken before any assertion, so a failing assertion still leaves the
        // evidence behind for the next person to look at.
        shoot("view-agenda.png")
        // Every row's time sits under its own title. Pairing the tagged nodes rather than looking a
        // time up by its text matters: two events at five in the afternoon share that text.
        val titles = compose.onAllNodesWithTag("agenda-event-title", useUnmergedTree = true).fetchSemanticsNodes()
        val times = compose.onAllNodesWithTag("agenda-event-time", useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("no agenda row carried a title", titles.isNotEmpty())
        assertEquals("every title needs its own time line", titles.size, times.size)
        // The first title and the first time are the first row's two lines, in tree order.
        val title = titles.first().boundsInRoot
        val time = times.first().boundsInRoot
        assertTrue(
            "a time line sat beside its title instead of under it: title $title, time $time",
            time.top >= title.bottom - 2f
        )
        // Tomorrow is named rather than left for the reader to work out from a weekday.
        val tomorrowTag = "agenda-day-" + LocalDate.now().plusDays(1)
        val tomorrowHeader = compose.onNodeWithTag(tomorrowTag).fetchSemanticsNode()
        val tomorrowText = tomorrowHeader.config[SemanticsProperties.Text].joinToString("") { it.text }
        assertTrue("the tomorrow header should start with غداً, was $tomorrowText", tomorrowText.startsWith("غداً"))
        // already captured above
    }
}
