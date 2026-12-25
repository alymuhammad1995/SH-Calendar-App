package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.EventRef
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * Moving between the five views: the screen he left goes, the one he asked for arrives, and for a
 * moment both are on screen at once. That moment is the risk — a transition that never finishes
 * leaves two screens stacked on top of each other, and the tabs stop meaning anything.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class ViewTransitionTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)

    @Test
    fun movingFromTheMonthToTheDayLeavesOneScreenBehind() {
        var mode by mutableStateOf(0)
        compose.setContent {
            AppRoot(dark = false) {
                CalendarScreenContent(
                    mode = mode,
                    month = YearMonth.of(2026, 12),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = emptyMap(),
                    flatEvents = listOf(
                        EventRef(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60)
                    ),
                    today = today,
                    onModeChange = { mode = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("month-title").assertIsDisplayed()

        mode = 2
        // Past the end of the transition: nothing is half way.
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("day-date").assertIsDisplayed()
        assertFalse(
            "the month must not still be under the day",
            compose.onAllNodesWithTag("month-title").fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun everyViewCanBeReachedAndNoneIsLeftOver() {
        var mode by mutableStateOf(0)
        compose.setContent {
            AppRoot(dark = false) {
                CalendarScreenContent(
                    mode = mode,
                    month = YearMonth.of(2026, 12),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = emptyMap(),
                    flatEvents = emptyList(),
                    today = today,
                    onModeChange = { mode = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        val screens = mapOf(0 to "month-title", 1 to "week-range", 2 to "day-date", 4 to "agenda-empty")
        for ((target, tag) in screens) {
            mode = target
            compose.mainClock.advanceTimeBy(600)
            assertTrue("view $target did not arrive", compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty())
            screens.forEach { (other, otherTag) ->
                if (other != target) {
                    assertFalse(
                        "view $other was left on screen while view $target was shown",
                        compose.onAllNodesWithTag(otherTag).fetchSemanticsNodes().isNotEmpty()
                    )
                }
            }
        }
    }
}
