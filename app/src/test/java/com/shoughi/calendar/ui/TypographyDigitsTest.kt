package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.DigitStyle
import com.shoughi.calendar.DigitsSetting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The digits, in the places the app used to write its own: the update window's percentage and the
 * length of an event in the settings. Arabic reads «٤٢%» and «٤٥ دقيقة»; English reads 42% and
 * 45 minutes, whatever the digit setting says, because English is always Western digits.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class TypographyDigitsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theUpdatePercentageIsWrittenInArabicDigits() {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        compose.setContent {
            AppRoot(dark = false) {
                UpdateDialog(
                    version = "1.0.3",
                    progress = 42,
                    arabic = true,
                    onUpdateNow = {},
                    onLater = {}
                )
            }
        }
        compose.onNodeWithText("٤٢%").assertIsDisplayed()
    }

    @Test
    fun theUpdatePercentageFollowsTheDigitSetting() {
        DigitsSetting.setForTest(DigitStyle.WESTERN)
        compose.setContent {
            AppRoot(dark = false) {
                UpdateDialog(
                    version = "1.0.3",
                    progress = 42,
                    arabic = true,
                    onUpdateNow = {},
                    onLater = {}
                )
            }
        }
        compose.onNodeWithText("42%").assertIsDisplayed()
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
    fun englishGetsWesternDigitsInTheEventLength() {
        DigitsSetting.setForTest(DigitStyle.ARABIC_INDIC)
        compose.setContent {
            AppRoot(dark = false, arabic = false) {
                SettingsSheet(
                    mode = com.shoughi.calendar.ui.theme.ThemeMode.AUTO,
                    onPick = {},
                    language = com.shoughi.calendar.Language.ENGLISH,
                    digits = DigitStyle.ARABIC_INDIC,
                    defaultDuration = 45,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        // 45 is not one of the named lengths, so the row writes the number itself: in English that
        // number is 45, not ٤٥, even when the Arabic digits are the ones chosen.
        // It may sit below the fold of a scrolling sheet; what matters is the words, not the scroll.
        compose.onNodeWithText("45 minutes").assertExists()
    }
}
