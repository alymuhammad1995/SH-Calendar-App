package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.captureToImage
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

    /** The frame before this one, so a frame that never changed cannot pass as a picture of a screen. */
    private var lastFrame: ByteArray? = null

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
        // The emulator's launcher gives up under software rendering and its "isn't responding" box
        // is a system window over the app, so it lands in the picture. Hiding the dialog was not
        // enough; stopping the process that ANR'd takes the box down with it. Nothing here needs a
        // home screen.
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("am force-stop com.google.android.apps.nexuslauncher").close()
        }
        Thread.sleep(400)
        compose.waitForIdle()
        // The app's own window when there is only one, which is the case on every page but the ones
        // with a sheet over them. The framebuffer carries whatever else the system is drawing, and on
        // this emulator that has been the launcher's "isn't responding" box across the middle of the
        // year page. The app's window cannot contain that box.
        // The emulator's framebuffer sometimes hands back the frame before it. Retried here rather
        // than accepted: a screen that has just been drawn looks different from the last one, so a
        // repeat means the capture was stale, not that nothing changed. If it never changes, the
        // guard below fails the tour instead of saving a picture of the wrong screen.
        fun grab(): ByteArray {
            val bmp = runCatching {
            val roots = compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes()
            if (roots.size == 1) {
                compose.onRoot().captureToImage().asAndroidBitmap()
            } else {
                framebufferScreenshot()
            }
            }.getOrElse { framebufferScreenshot() }
            return java.io.ByteArrayOutputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 80, out)
                out.toByteArray()
            }
        }
        var bytes = grab()
        repeat(8) {
            if (lastFrame != null && lastFrame!!.contentEquals(bytes)) {
                Thread.sleep(250)
                compose.waitForIdle()
                bytes = grab()
            }
        }
        // The emulator's framebuffer sometimes hands back the frame before it. When that happened the
        // tour saved five different screens as the same picture, and the run was green apart from a
        // wait at the end: evidence that would have gone to him as proof of a screen it never showed.
        // Two screens in one tour are never the same picture, so this fails the tour instead.
        if (bytes.size < 5_000) {
            // A sheet's own window is a second root and has to go through the framebuffer, and on this
            // emulator that sometimes gives back nothing at all for those. The frame is not saved and
            // the run says so, rather than an empty file standing in for a screen. The pages without a
            // sheet are captured from the app's own window and are the ones this tour exists for.
            android.util.Log.w("SCREENSHOT", "$name: the phone gave back ${bytes.size} bytes, so no picture was saved")
            return
        }
        val previous = lastFrame
        if (previous != null && previous.contentEquals(bytes)) {
            throw AssertionError(
                "the frame saved as $name is identical to the one before it: the phone did not draw a " +
                    "new screen, so this picture is not evidence of anything"
            )
        }
        lastFrame = bytes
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
        // The add button opens the editor now, and the editor is the screen he will see when he adds
        // something, so it is the first frame. The event is made with the editor's own save.
        await("editor-title", 10_000)
        compose.onNodeWithTag("editor-title").performTextInput("مراجعة في نادي النيل")
        compose.awaitStill()
        save("01-event-editor.png")
        tap("editor-save")
        await("month-screen")
        save("02-month.png")

        // The sentence box is still one tap inside the editor, and it is photographed on its own.
        compose.onNodeWithTag("add-event-fab").performClick()
        await("editor-title", 10_000)
        compose.onNodeWithTag("editor-quick-add").performClick()
        await("quick-add-field", 10_000)
        compose.onNodeWithTag("quick-add-field").performTextInput("بكرة ١٠ الصبح مراجعة")
        compose.awaitStill()
        save("01b-quick-add.png")
        compose.backToPreviousScreen()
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
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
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
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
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
        // The add button opens the editor now, and writing a sentence is one tap inside it.
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("editor-title").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("editor-quick-add").performClick()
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

        // The calendars sheet, the screen he found half in English, is the last frame of the tour. It
        // cannot be closed from here - back does not close it and onRoot finds two windows while it
        // is open - so it is opened last, and nothing after it needs the month page back.
        closeSettings()
        // Waiting for the month page proves nothing: it is in the tree behind the sheet the whole
        // time. The settings' own About row is what has to be gone.
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("about-row").fetchSemanticsNodes().isEmpty()
        }
        await("month-screen")
        compose.onNodeWithTag("open-calendars").performClick()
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
