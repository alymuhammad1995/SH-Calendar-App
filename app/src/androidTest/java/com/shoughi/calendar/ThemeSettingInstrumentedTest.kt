package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.ui.theme.ThemeMode
import com.shoughi.calendar.ui.theme.ThemeSettings
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * The theme the user picks in settings is what the app paints, on any API level, whatever the phone
 * is set to. This is the dark-mode proof that does not depend on the system's night flag.
 */
@RunWith(AndroidJUnit4::class)
class ThemeSettingInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @org.junit.After
    fun backToAutomatic() {
        // A failure halfway through must not leave the app dark for every test that runs after it.
        runCatching { ThemeSettings.setForTest(ThemeMode.AUTO) }
    }

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun luminance(): Double {
        compose.waitForIdle()
        val bitmap: Bitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            compose.onRoot().captureToImage().asAndroidBitmap()
        } else {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        }
        val pixel = bitmap.getPixel(2, 2)
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
    }

    private fun save(name: String) {
        val bitmap: Bitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            compose.onRoot().captureToImage().asAndroidBitmap()
        } else {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        }
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun pick(mode: ThemeMode) {
        compose.onNodeWithTag("open-settings").performClick()
        compose.awaitTag("row-theme", 10000)
        compose.onNodeWithTag("row-theme").performClick()
        compose.awaitTag("theme-${mode.name}", 10000)
        compose.onNodeWithTag("theme-${mode.name}").performClick()
        compose.backToPreviousScreen()
        compose.awaitTag("month-screen", 10000)
        compose.waitForIdle()
    }

    @Test
    fun theWeekStartSettingReordersTheMonth() {
        awaitTag("month-screen")
        val before = textOf("weekday-header-0")
        compose.onNodeWithTag("open-settings").performClick()
        compose.awaitTag("row-week-start", 10000)
        compose.onNodeWithTag("row-week-start").performClick()
        compose.awaitTag("week-start-FRIDAY", 10000)
        compose.onNodeWithTag("week-start-FRIDAY").performClick()
        compose.backToPreviousScreen()
        awaitTag("month-screen")
        val after = textOf("weekday-header-0")
        assertTrue(
            "the first column of the month should change with the week start, was $before and is $after",
            before != after
        )
        // Put Saturday back for the tests that follow.
        compose.onNodeWithTag("open-settings").performClick()
        compose.awaitTag("row-week-start", 10000)
        compose.onNodeWithTag("row-week-start").performClick()
        compose.awaitTag("week-start-SATURDAY", 10000)
        compose.onNodeWithTag("week-start-SATURDAY").performClick()
        compose.backToPreviousScreen()
    }

    private fun textOf(tag: String): String =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text } ?: ""

    private fun awaitTag(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun darkAndBlackArePaintedWhenChosenAndAutomaticGoesBackToThePhone() {
        await("month-screen")

        pick(ThemeMode.DARK)
        val dark = luminance()
        save("theme-chosen-dark.png")
        assertTrue("choosing dark should paint dark, the background is $dark", dark < 0.2)

        pick(ThemeMode.BLACK)
        val black = luminance()
        save("theme-chosen-black.png")
        assertTrue("choosing black should paint black, the background is $black", black < 0.05)

        pick(ThemeMode.LIGHT)
        val light = luminance()
        save("theme-chosen-light.png")
        assertTrue("choosing light should paint light, the background is $light", light > 0.8)

        pick(ThemeMode.AUTO)
        val auto = luminance()
        val systemNight = (InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration.uiMode
            and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (systemNight) {
            assertTrue("automatic should follow a dark phone, the background is $auto", auto < 0.2)
        } else {
            assertTrue("automatic should follow a light phone, the background is $auto", auto > 0.8)
        }
        save("theme-chosen-auto.png")
    }
}
