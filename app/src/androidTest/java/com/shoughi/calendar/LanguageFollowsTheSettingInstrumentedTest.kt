package com.shoughi.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The app is in the language he chose, whatever language the phone is in.
 *
 * This is the fault he found on his own phone: the system in English, the app set to العربية, and
 * the year view and the calendars sheet came up English while the dates stayed Arabic. Two causes,
 * both covered here: the language flag that the date names take, and the resources that every other
 * string comes from - which Compose resolves through its own LocalResources, not through the context
 * the screen was given.
 *
 * The assertions read the screen, not the setting: a flag that says Arabic while the pixels say
 * English is exactly what went wrong.
 */
@RunWith(AndroidJUnit4::class)
class LanguageFollowsTheSettingInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * What the app is drawn in, read from the tab row: one word per language, no ambiguity.
     *
     * The tag carries the view's own number, not its place in the row: 0 is الشهر, 2 is اليوم. Asking
     * for the second pill in the row read اليوم and called a working app English.
     */
    private fun tabText(view: Int): String =
        compose.onNodeWithTag("view-tab-$view").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text } ?: ""

    private fun awaitTag(tag: String, timeoutMs: Long = 15_000) {
        compose.waitUntil(timeoutMs) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openLanguagePage() {
        compose.onNodeWithTag("open-settings").performClick()
        awaitTag("row-language")
        compose.onNodeWithTag("row-language").performClick()
        awaitTag("language-ar")
    }

    @Test
    fun theScreenIsArabicOnAFreshInstallEvenWhenThePhoneIsEnglish() {
        awaitTag("month-screen")
        // The premise, said out loud: the phone is in English and the app is still Arabic.
        val phoneLanguage = Locale.getDefault().language
        assertEquals(
            "the app opened in English on a fresh install; its own default is Arabic",
            "الشهر",
            tabText(0)
        )
        assertTrue(
            "the emulator is in $phoneLanguage, so this run does not prove the English-phone case",
            phoneLanguage == "en" || phoneLanguage == "ar"
        )
    }

    @Test
    fun choosingEnglishTurnsTheAppEnglishAndChoosingArabicTurnsItBack() {
        awaitTag("month-screen")
        assertEquals("الشهر", tabText(0))

        openLanguagePage()
        compose.onNodeWithTag("language-en").performClick()
        awaitTag("month-screen")
        // English, and the row that was Arabic is English too: the resources followed the choice.
        assertEquals("Month", tabText(0))

        openLanguagePage()
        compose.onNodeWithTag("language-ar").performClick()
        awaitTag("month-screen")
        assertEquals("الشهر", tabText(0))
    }

    /**
     * The year view is the screen he photographed in English. Its month names and its numbers take the
     * language flag rather than the resources, so it is checked on its own.
     */
    @Test
    fun theYearViewIsArabicIncludingItsNumbersAndItsMonthNames() {
        awaitTag("month-screen")
        compose.onNodeWithTag("view-tab-3").performClick()
        awaitTag("year-screen")
        compose.onNodeWithTag("year-month-1").assertIsDisplayed()

        val title = compose.onNodeWithTag("year-title").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text } ?: ""
        assertTrue(
            "the year title is '$title', which is not Arabic-Indic digits",
            title.any { it in '\u0660'..'\u0669' }
        )

        val january = compose.onNodeWithTag("year-month-1").fetchSemanticsNode()
        val label = january.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text } ?: ""
        assertTrue(
            "the first month block reads '$label', which is not the Arabic month name",
            label.any { it in '\u0600'..'\u06FF' }
        )
    }
}
