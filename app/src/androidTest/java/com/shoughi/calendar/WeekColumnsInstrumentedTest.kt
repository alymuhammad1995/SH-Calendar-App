package com.shoughi.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Geometry, not looks: seven day labels, seven day columns, every label inside its own column, and
 * the columns the same width. A week that draws six columns for seven days is exactly the defect
 * this test exists to catch, and it cannot be missed by an eye that only sees the top of the grid.
 */
@RunWith(AndroidJUnit4::class)
class WeekColumnsInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun bounds(tag: String) =
        compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun everyDayLabelSitsInsideItsOwnDayColumn() {
        await("month-screen")
        compose.onNodeWithTag("view-tab-1").scrollToIfPossible().performClick()
        await("week-screen")

        val labels = (0..6).map { bounds("day-label-$it") }
        val columns = (0..6).map { bounds("day-column-$it") }
        assertEquals("seven day labels are drawn", 7, labels.size)
        assertEquals("seven day columns are drawn", 7, columns.size)

        // All seven columns carry the same width, give or take the separator.
        val widths = columns.map { it.width }
        val spread = widths.max() - widths.min()
        assertTrue("day columns differ in width: $widths", spread <= 3f)

        // Every label is over its own column, in the same order.
        for (i in 0..6) {
            val centre = labels[i].center.x
            assertTrue(
                "label $i centre $centre is outside its column ${columns[i]}",
                centre >= columns[i].left && centre <= columns[i].right
            )
        }

        // Neighbouring columns touch: no day is missing between them.
        for (i in 0..5) {
            val gap = abs(columns[i].left - columns[i + 1].right)
            assertTrue(
                "columns $i and ${i + 1} do not meet: ${columns[i]} and ${columns[i + 1]}",
                gap <= 3f
            )
        }

        // The row runs right to left: index 0 is the rightmost, as the letters are drawn.
        assertTrue(
            "the day order does not run right to left: ${labels.map { it.center.x }}",
            labels[0].center.x > labels[6].center.x
        )
    }
}
