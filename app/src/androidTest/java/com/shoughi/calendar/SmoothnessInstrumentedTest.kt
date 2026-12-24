package com.shoughi.calendar

import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The frame timings of the things he does, measured on the emulator instead of assumed.
 *
 * "عايز سلاسة في الاستخدام" is not a thing a person can argue with, and it is not a thing a screenshot
 * can show either. So each interaction he named is driven here and the frames the app actually drew
 * are read back out of `dumpsys gfxinfo`: total frames, how many missed a frame, and the 50th, 90th,
 * 95th and 99th percentile frame time. The numbers are written to the log so they come home with the
 * run, and the assertion is only a floor: an emulator is not a phone, and a tight threshold here
 * would fail for the emulator's reasons rather than the app's.
 */
@RunWith(AndroidJUnit4::class)
class SmoothnessInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val packageName get() = instrumentation.targetContext.packageName

    private fun shell(command: String): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return FileInputStream(descriptor.fileDescriptor).use { it.readBytes().toString(Charsets.UTF_8) }
    }

    private fun awaitTag(tag: String, timeoutMs: Long = 15_000) {
        compose.waitUntil(timeoutMs) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private data class Frames(
        val total: Int,
        val janky: Int,
        val p50: Int,
        val p90: Int,
        val p95: Int,
        val p99: Int
    ) {
        val jankPercent: Int get() = if (total == 0) 0 else (janky * 100) / total
        override fun toString(): String =
            "$total frames, $janky janky ($jankPercent%), p50 ${p50}ms, p90 ${p90}ms, p95 ${p95}ms, p99 ${p99}ms"
    }

    private fun reset() {
        shell("dumpsys gfxinfo $packageName reset")
    }

    private fun read(label: String): Frames {
        val dump = shell("dumpsys gfxinfo $packageName")
        fun int(pattern: String): Int =
            Regex(pattern).find(dump)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val frames = Frames(
            total = int("Total frames rendered: (\\d+)"),
            janky = int("Janky frames: (\\d+)"),
            p50 = int("50th percentile: (\\d+)ms"),
            p90 = int("90th percentile: (\\d+)ms"),
            p95 = int("95th percentile: (\\d+)ms"),
            p99 = int("99th percentile: (\\d+)ms")
        )
        Log.i("SMOOTH", "$label: $frames")
        return frames
    }

    private fun measure(label: String, block: () -> Unit): Frames {
        reset()
        block()
        compose.waitForIdle()
        Thread.sleep(400)
        return read(label)
    }

    @Test
    fun theThingsHeDoesDrawTheirFrames() {
        awaitTag("month-screen")
        // A first pass so nothing below is measuring the app's own cold start.
        compose.onNodeWithTag("view-tab-3").performClick()
        awaitTag("year-screen")
        compose.onNodeWithTag("view-tab-0").performClick()
        awaitTag("month-screen")
        compose.waitForIdle()

        val switching = measure("switching Day, Week, Month, Year, Agenda twice") {
            repeat(2) {
                listOf("0", "1", "2", "3", "4").forEach { tab ->
                    compose.onNodeWithTag("view-tab-$tab").performClick()
                    compose.waitForIdle()
                }
            }
            compose.onNodeWithTag("view-tab-0").performClick()
            awaitTag("month-screen")
        }

        val yearPage = measure("drawing the year page, twelve months at once") {
            compose.onNodeWithTag("view-tab-3").performClick()
            awaitTag("year-screen")
            compose.waitForIdle()
            Thread.sleep(300)
        }

        val sheets = measure("opening and closing the calendars and settings sheets") {
            repeat(2) {
                compose.onNodeWithTag("open-calendars").performClick()
                awaitTag("add-calendar")
                compose.backToPreviousScreen()
                awaitTag("month-screen")
                compose.onNodeWithTag("open-settings").performClick()
                awaitTag("row-theme")
                compose.backToPreviousScreen()
                awaitTag("month-screen")
            }
        }

        // Back to the month page so the run ends where it started.
        compose.onNodeWithTag("view-tab-0").performClick()
        awaitTag("month-screen")

        listOf(switching, yearPage, sheets).forEach {
            assertTrue("no frames were rendered at all, so nothing was measured", it.total > 0)
            assertTrue(
                "the app is drawing slower than a frame every other frame on this emulator: $it",
                it.p95 <= 50
            )
        }
    }
}
