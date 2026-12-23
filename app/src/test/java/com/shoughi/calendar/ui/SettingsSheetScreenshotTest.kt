package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The settings sheet drawn for real, with the Hijri row in it: five steps, the chosen one filled,
 * and the words under them saying what the step means.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun draw(adjustment: Int, dark: Boolean = false) {
        compose.setContent {
            AppRoot(dark = dark) {
                SettingsSheet(
                    // The chosen row has to agree with the surface it is drawn on, or the capture
                    // shows a light theme with "light" ticked while the screen is dark.
                    mode = if (dark) com.shoughi.calendar.ui.theme.ThemeMode.DARK
                    else com.shoughi.calendar.ui.theme.ThemeMode.LIGHT,
                    onPick = {},
                    hijriAdjustment = adjustment,
                    onHijriAdjustment = {},
                    primaryCalendar = PrimaryCalendar.HIJRI,
                    onPrimaryCalendar = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theHijriRowAtThreeHundredAndTwenty() {
        draw(adjustment = 1)
        compose.onRoot().captureChecked("build/screenshots/settings-hijri-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-night-xhdpi")
    fun theHijriRowInTheDark() {
        draw(adjustment = 2, dark = true)
        compose.onRoot().captureChecked("build/screenshots/settings-hijri-320-dark.png")
    }
}
