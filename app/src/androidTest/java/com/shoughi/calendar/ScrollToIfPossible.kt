package com.shoughi.calendar

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo

/**
 * Scrolls a node into view when it lives inside something scrollable, and does nothing when it does
 * not.
 *
 * performScrollTo throws when a node has no scrollable ancestor, and that difference is about the
 * layout rather than about the screen: the view tabs sit in a fixed row while a settings row sits
 * inside the sheet's column. A test that means "tap the thing with this tag" should not have to
 * know which of the two it is, and should not fail when the layout moves a row out of a scroller.
 */
fun SemanticsNodeInteraction.scrollToIfPossible(): SemanticsNodeInteraction {
    runCatching { performScrollTo() }
    return this
}

/**
 * Waits for a tag, and when it never appears says what was on the screen instead.
 *
 * A bare waitUntil that times out prints "condition still not satisfied", which tells the next
 * person nothing: not which tag was missing, not what the screen had become. This throws the list of
 * tags that were there, so a red run names its own cause.
 */
fun androidx.compose.ui.test.junit4.ComposeTestRule.awaitTag(
    tag: String,
    timeoutMs: Long = 15_000,
    mustBeDisplayed: Boolean = true
) {
    try {
        waitUntil(timeoutMs) {
            onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
        val present = onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.TestTag),
            useUnmergedTree = true
        ).fetchSemanticsNodes().mapNotNull {
            it.config.getOrNull(SemanticsProperties.TestTag)
        }.distinct().sorted()
        throw AssertionError(
            "waited " + timeoutMs + "ms for '" + tag + "'; the screen had: " + present.joinToString(", "),
            timeout
        )
    }
    if (mustBeDisplayed) onNodeWithTag(tag).assertIsDisplayed()
}
