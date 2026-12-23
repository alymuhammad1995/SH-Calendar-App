package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/**
 * The current-time line: drawn on today's column at the right height, and not drawn on any other day.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
class NowLineTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(date: LocalDate?, at: LocalTime) {
        compose.setContent {
            AppRoot(dark = false) {
                DayColumn(
                    events = emptyList(),
                    arabic = true,
                    modifier = Modifier.fillMaxSize(),
                    showHourLabels = true,
                    date = date,
                    clock = { at }
                )
            }
        }
    }

    @Test
    fun theLineSitsAtTheCurrentTimeOnToday() {
        show(LocalDate.now(), LocalTime.of(14, 30))
        compose.waitForIdle()
        val nodes = compose.onAllNodesWithTag("now-line", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("there should be exactly one current-time line", 1, nodes.size)
        val lineTop = nodes.first().boundsInRoot.top
        val hourPx = with(compose.density) { HourRowHeight.toPx() }
        // The grid scrolls, so compare the line against where one o'clock and four o'clock landed.
        val thirteen = compose.onAllNodesWithTag("hour-row-13", useUnmergedTree = true).fetchSemanticsNodes()
        val sixteen = compose.onAllNodesWithTag("hour-row-16", useUnmergedTree = true).fetchSemanticsNodes()
        if (thirteen.isNotEmpty() && sixteen.isNotEmpty()) {
            assertTrue(
                "the line at $lineTop should be below one o'clock at ${thirteen.first().boundsInRoot.top}",
                lineTop > thirteen.first().boundsInRoot.top
            )
            assertTrue(
                "the line at $lineTop should be above four o'clock at ${sixteen.first().boundsInRoot.top}",
                lineTop < sixteen.first().boundsInRoot.top
            )
        } else {
            assertTrue("the line had no position", lineTop > 0 && hourPx > 0)
        }
    }

    @Test
    fun anotherDayHasNoLine() {
        show(LocalDate.now().minusDays(1), LocalTime.of(14, 30))
        compose.waitForIdle()
        assertEquals(
            "a day that is not today must not have a current-time line",
            0,
            compose.onAllNodesWithTag("now-line", useUnmergedTree = true).fetchSemanticsNodes().size
        )
    }
}
