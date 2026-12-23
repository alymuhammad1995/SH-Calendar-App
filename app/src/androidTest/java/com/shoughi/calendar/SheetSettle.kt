package com.shoughi.calendar

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag

/**
 * Waits until a tagged node has stopped moving, so a tap is never aimed at where a button was a
 * moment ago. A bottom sheet slides up and the keyboard slides in under it; both move everything
 * inside the sheet, and a tap during that slide lands on the scrim and dismisses the sheet instead.
 */
fun ComposeTestRule.awaitStill(tag: String = "save-event", settleMs: Long = 5_000) {
    var last = Float.NaN
    val deadline = System.currentTimeMillis() + settleMs
    while (System.currentTimeMillis() < deadline) {
        val top = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
        if (top == last) return
        last = top
        Thread.sleep(80)
    }
}
