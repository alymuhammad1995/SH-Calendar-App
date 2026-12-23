package com.shoughi.calendar

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry

/**
 * The back key, pressed the way the phone presses it.
 *
 * Espresso.pressBack() first looks for a window that has focus and is not waiting on a layout, and on
 * a headless emulator that look times out even though the app is in front. This sends the key into
 * the input pipeline instead, so whatever is in front receives it: a sheet or a page closes, and only
 * a back with nothing left to close leaves the app.
 */
fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.backToPreviousScreen() {
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
    waitForIdle()
}
