package com.shoughi.calendar.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.DigitStyle
import com.shoughi.calendar.DigitsSetting
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The window in front of a restore: what the file holds, what the phone holds, and two answers. It
 * is the last place a restore can be stopped, so both counts have to be on it and both buttons have
 * to do what they say.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class RestorePreviewTest {

    @get:Rule
    val compose = createComposeRule()

    private var restored = 0
    private var cancelled = 0

    private fun show(fileCalendars: Int = 3, fileEvents: Int = 124, phoneCalendars: Int = 2, phoneEvents: Int = 100) {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        compose.setContent {
            AppRoot(dark = false) {
                RestorePreviewDialog(
                    fileCalendars = fileCalendars,
                    fileEvents = fileEvents,
                    phoneCalendars = phoneCalendars,
                    phoneEvents = phoneEvents,
                    arabic = true,
                    onRestore = { restored++ },
                    onCancel = { cancelled++ }
                )
            }
        }
    }

    @Test
    fun theWindowCountsTheFileAndThePhone() {
        show()
        compose.onNodeWithTag("restore-preview").assertIsDisplayed()
        compose.onNodeWithText("الملف فيه ٣ تقويم و١٢٤ موعد.").assertIsDisplayed()
        compose.onNodeWithText("وفي التطبيق الآن ٢ تقويم و١٠٠ موعد. الاستعادة تستبدلهم.").assertIsDisplayed()
    }

    @Test
    fun restoreIsOnlyWhatTheButtonSays() {
        show()
        compose.onNodeWithTag("restore-confirm").performClick()
        assertEquals(1, restored)
        assertEquals(0, cancelled)
    }

    @Test
    fun closingTheWindowTouchesNothing() {
        show()
        compose.onNodeWithTag("restore-cancel").performClick()
        assertEquals(0, restored)
        assertEquals(1, cancelled)
    }
}
