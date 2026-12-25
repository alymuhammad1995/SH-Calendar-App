package com.shoughi.calendar.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The first open: three lines, one button, and never again.
 *
 * A fresh install is the one state that cannot be reached again by hand, so it is worth holding: the
 * screen appears once, it says the three things, and pressing the button is what makes it stop
 * appearing.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class FirstRunTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun freshInstall() {
        FirstRunSetting.resetForTest(context)
    }

    @Test
    fun aFreshInstallHasNotBeenExplainedYet() {
        assertTrue(FirstRunSetting.needed(context))
        FirstRunSetting.done(context)
        assertFalse(FirstRunSetting.needed(context))
    }

    @Test
    fun theScreenSaysTheThreeThings() {
        compose.setContent { AppRoot(dark = false) { WelcomeScreen(onStart = {}) } }
        compose.onNodeWithTag("welcome").assertIsDisplayed()
        compose.onNodeWithText("أهلاً بيك").assertIsDisplayed()
        compose.onNodeWithTag("welcome-step-add").assertIsDisplayed()
        compose.onNodeWithTag("welcome-step-move").assertIsDisplayed()
        compose.onNodeWithTag("welcome-step-setup").assertIsDisplayed()
        compose.onNodeWithTag("welcome-start").assertIsDisplayed()
    }

    @Test
    fun theButtonIsTheOnlyWayPastIt() {
        var started = 0
        compose.setContent { AppRoot(dark = false) { WelcomeScreen(onStart = { started++ }) } }
        compose.onNodeWithTag("welcome-start").performClick()
        assertEquals(1, started)
    }
}
