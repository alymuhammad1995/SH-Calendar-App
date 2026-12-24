package com.shoughi.calendar

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot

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

/**
 * Types a sentence into the quick add sheet, taps save, and waits for the sheet to close.
 *
 * The sheet slides up and the keyboard slides in under it, so a tap sent the instant the field has
 * text is aimed at where the button was a moment ago and is swallowed: the sheet stays open, nothing
 * is written, and the wait that follows times out with nothing to point at. It happened on API 34
 * large and on API 35 while the same step passed on every other level. So the tap is aimed only once
 * the sheet has settled, and aimed again if the sheet is still open after it, before this gives up.
 */
fun ComposeTestRule.saveQuickAdd(sentence: String, attempts: Int = 3) {
    onNodeWithTag("quick-add-field").performTextInput(sentence)
    repeat(attempts) {
        awaitStill()
        onNodeWithTag("save-event").performClick()
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            if (onAllNodesWithTag("quick-add-field").fetchSemanticsNodes().isEmpty()) return
            Thread.sleep(100)
        }
    }
    throw AssertionError(
        "the quick add sheet stayed open after $attempts taps on save, so nothing was written"
    )
}

