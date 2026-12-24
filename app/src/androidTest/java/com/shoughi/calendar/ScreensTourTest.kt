package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The tour: one real capture of every screen, taken from the running app.
 *
 * These are screenshots of the app on the emulator, not pictures drawn from the design code: what is
 * saved is what the phone showed. The files land in the app's own external folder, which the workflow
 * pulls off the device, because the emulator is gone the moment the run ends.
 */
@RunWith(AndroidJUnit4::class)
class ScreensTourTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun save(name: String) {
        compose.waitForIdle()
        // A reminder from an earlier test fires a heads-up banner over the top of the screen, and a
        // screenshot with a system banner across the header is not a picture of the app.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        androidx.core.app.NotificationManagerCompat.from(context).cancelAll()
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("cmd statusbar collapse").close()
        }
        Thread.sleep(400)
        compose.waitForIdle()
        val bitmap: Bitmap = framebufferScreenshot()
        val bytes = java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 80, out)
            out.toByteArray()
        }
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        val internal = File(
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
            "evidence"
        ).apply { mkdirs() }
        File(dir, name).writeBytes(bytes)
        // The internal copy too: the runner reads that one through `run-as`, which needs no storage
        // permission, and it is the only route that has not dropped a file in transit.
        File(internal, name).writeBytes(bytes)
        // Also through the log. The runner cannot read another app's folder on newer API levels, and a
        // pull that fails quietly left the screenshots on a dead emulator twice. The log always comes
        // home; the bytes are chunked because logcat drops very long lines.
        // Two passes of small chunks: logcat drops lines under load, and a dropped line in one pass
        // is recovered from the other. A truncated PNG is not a screenshot, so completeness matters
        // more than brevity here.
        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val chunks = encoded.chunked(800)
        repeat(2) { pass ->
            chunks.forEachIndexed { index, part ->
                android.util.Log.i("SCREENSHOT", name + "#" + index + "#" + pass + ":" + part)
            }
        }
        android.util.Log.i("SCREENSHOT-COUNT", name + "#" + chunks.size)
        android.util.Log.i("SCREENSHOT-DONE", name)
    }

    // Thirty seconds, not fifteen: a sheet on a loaded emulator once took longer than fifteen to
    // appear, on one level out of nine, while the same step passed everywhere else in that run.
    private fun await(tag: String, timeoutMs: Long = 30_000) {
        compose.waitUntil(timeoutMs) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tap(tag: String) {
        compose.awaitTag(tag, 10_000, mustBeDisplayed = false)
        compose.onNodeWithTag(tag).scrollToIfPossible()
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun openSettings() {
        tap("open-settings")
        await("row-theme")
    }

    private fun closeSettings() {
        compose.backToPreviousScreen()
        await("month-screen")
    }

    /**
     * The theme the frames are taken in.
     *
     * The ten frames used to be whatever the emulator happened to be set to, which was the light
     * theme on an Arabic phone. He reads the app in the dark theme on a phone whose system language
     * is English, so that is the profile the frames have to be taken in: `-e theme dark` asks for it,
     * and the app's own language stays Arabic because that is the app's default and his setting.
     */
    private val wantedTheme: String =
        InstrumentationRegistry.getArguments().getString("theme") ?: "auto"

    @Test
    fun everyScreenPhotographed() {
        if (wantedTheme == "dark") {
            com.shoughi.calendar.ui.theme.ThemeSettings.set(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.shoughi.calendar.ui.theme.ThemeMode.DARK
            )
        }
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        await("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ١٠ الصبح مراجعة في نادي النيل")
        compose.awaitStill()
        save("01-event-editor.png")
        tap("save-event")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        save("02-month.png")

        // The calendars sheet was the screen he found half in English, and no frame of it existed.
        // Taken here, off the month page, and not at the end of the tour: after the settings sheet
        // has been used, its About page is still open and there is no calendars button to tap.
        compose.onNodeWithTag("open-calendars").performClick()
        await("add-calendar")
        compose.waitForIdle()
        Thread.sleep(600)
        save("02b-calendars.png")
        // Closed by the sheet's own route, a tap on the scrim above it; the back key does not close
        // this one. Back is the fallback, and the sheet being gone is what is actually checked.
        compose.onRoot().performTouchInput { click(Offset(centerX, 40f)) }
        compose.waitForIdle()
        Thread.sleep(700)
        if (compose.onAllNodesWithTag("add-calendar").fetchSemanticsNodes().isNotEmpty()) {
            compose.backToPreviousScreen()
            Thread.sleep(700)
        }
        await("month-screen")


        tap("view-tab-1"); await("week-screen"); save("03-week.png")
        tap("view-tab-2"); await("day-screen"); save("04-day.png")
        tap("view-tab-3"); await("year-screen"); save("05-year.png")
        tap("view-tab-4"); await("agenda-screen"); save("06-agenda.png")
        tap("view-tab-0"); await("month-screen")

        openSettings(); save("07-settings.png")
        tap("row-google-sync"); await("google-sign-in"); save("08-google-sync.png")
        // One back closes the whole sheet, whatever page it is showing, so the next page is reached by
        // opening the sheet again rather than by stepping back through it.
        closeSettings()
        openSettings(); tap("row-widget-style"); await("widget-style-CLEAR"); save("09-widget-style.png")
        closeSettings()
        openSettings(); tap("about-row")
        compose.waitForIdle()
        Thread.sleep(600)
        save("10-about.png")

        if (wantedTheme == "dark") {
            com.shoughi.calendar.ui.theme.ThemeSettings.set(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.shoughi.calendar.ui.theme.ThemeMode.DARK
            )
        }
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        await("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ١٠ الصبح مراجعة في نادي النيل")
        compose.awaitStill()
        save("01-event-editor.png")
        tap("save-event")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        save("02-month.png")

        tap("view-tab-1"); await("week-screen"); save("03-week.png")
        tap("view-tab-2"); await("day-screen"); save("04-day.png")
        tap("view-tab-3"); await("year-screen"); save("05-year.png")
        tap("view-tab-4"); await("agenda-screen"); save("06-agenda.png")
        tap("view-tab-0"); await("month-screen")

        openSettings(); save("07-settings.png")
        tap("row-google-sync"); await("google-sign-in"); save("08-google-sync.png")
        // One back closes the whole sheet, whatever page it is showing, so the next page is reached by
        // opening the sheet again rather than by stepping back through it.
        closeSettings()
        openSettings(); tap("row-widget-style"); await("widget-style-CLEAR"); save("09-widget-style.png")
        closeSettings()
        openSettings(); tap("about-row")
        compose.waitForIdle()
        Thread.sleep(600)
        save("10-about.png")

        if (wantedTheme == "dark") {
            com.shoughi.calendar.ui.theme.ThemeSettings.set(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.shoughi.calendar.ui.theme.ThemeMode.DARK
            )
        }
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        await("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ١٠ الصبح مراجعة في نادي النيل")
        compose.awaitStill()
        save("01-event-editor.png")
        tap("save-event")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        save("02-month.png")


        tap("view-tab-1"); await("week-screen"); save("03-week.png")
        tap("view-tab-2"); await("day-screen"); save("04-day.png")
        tap("view-tab-3"); await("year-screen"); save("05-year.png")
        tap("view-tab-4"); await("agenda-screen"); save("06-agenda.png")
        tap("view-tab-0"); await("month-screen")

        openSettings(); save("07-settings.png")
        tap("row-google-sync"); await("google-sign-in"); save("08-google-sync.png")
        // One back closes the whole sheet, whatever page it is showing, so the next page is reached by
        // opening the sheet again rather than by stepping back through it.
        closeSettings()
        openSettings(); tap("row-widget-style"); await("widget-style-CLEAR"); save("09-widget-style.png")
        closeSettings()
        openSettings(); tap("about-row")
        compose.waitForIdle()
        Thread.sleep(600)
        save("10-about.png")

        if (wantedTheme == "dark") {
            com.shoughi.calendar.ui.theme.ThemeSettings.set(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.shoughi.calendar.ui.theme.ThemeMode.DARK
            )
        }
        await("month-screen")
        compose.onNodeWithTag("add-event-fab").performClick()
        await("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ١٠ الصبح مراجعة في نادي النيل")
        compose.awaitStill()
        save("01-event-editor.png")
        tap("save-event")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        save("02-month.png")

        tap("view-tab-1"); await("week-screen"); save("03-week.png")
        tap("view-tab-2"); await("day-screen"); save("04-day.png")
        tap("view-tab-3"); await("year-screen"); save("05-year.png")
        tap("view-tab-4"); await("agenda-screen"); save("06-agenda.png")
        tap("view-tab-0"); await("month-screen")

        openSettings(); save("07-settings.png")
        tap("row-google-sync"); await("google-sign-in"); save("08-google-sync.png")
        // One back closes the whole sheet, whatever page it is showing, so the next page is reached by
        // opening the sheet again rather than by stepping back through it.
        closeSettings()
        openSettings(); tap("row-widget-style"); await("widget-style-CLEAR"); save("09-widget-style.png")
        closeSettings()
        openSettings(); tap("about-row")
        compose.waitForIdle()
        Thread.sleep(600)
        save("10-about.png")

        // The calendars sheet was the screen he found half in English, and no frame of it existed:
        // the tour photographed the settings sheet and never this one. It is photographed here, with
        // the occasion calendars in it, so the next complaint about it can be answered with pixels.
        closeSettings()
        // The settings rows have to be gone before the next sheet opens. Waiting for the month page
        // was not enough: it is in the tree behind the sheet the whole time, so the wait returned at
        // once and the first calendars frame caught the settings sheet still sliding out behind it.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("row-theme").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        // The sheet's window is still finishing as its rows go, and the first tap after it was eaten.
        // The tap is tried until the sheet it opens is actually there.
        Thread.sleep(800)
        var opened = false
        repeat(3) {
            if (!opened) {
                compose.onNodeWithTag("open-calendars").performClick()
                Thread.sleep(700)
                opened = compose.onAllNodesWithTag("add-calendar").fetchSemanticsNodes().isNotEmpty()
            }
        }
        await("add-calendar")
        compose.waitForIdle()
        Thread.sleep(600)
        save("11-calendars.png")

        if (wantedTheme == "dark") {
            // Left as it was found: the tests after this one expect the phone's own appearance.
            com.shoughi.calendar.ui.theme.ThemeSettings.set(
                InstrumentationRegistry.getInstrumentation().targetContext,
                com.shoughi.calendar.ui.theme.ThemeMode.AUTO
            )
        }
    }
}
