package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.EventRef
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
 * The month on a wide screen: the grid on one side and the selected day on the other, the way a
 * paper diary opens. On a phone the day stays under the grid, and that has to stay true — a phone
 * forced into two columns is a phone with two unreadable ones.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)

    private fun render() {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.of(2026, 12),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = mapOf(
                        today to listOf(
                            CalendarEvent(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60)
                        )
                    ),
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun rects() = bounds("month-grid-column") to bounds("selected-day-column")

    /** Side by side: the two columns overlap vertically and not horizontally, whichever way RTL runs. */
    private fun sideBySide(): Boolean {
        val (grid, day) = rects()
        val overlapVertically = grid.top.value < day.bottom.value && day.top.value < grid.bottom.value
        val apartHorizontally = grid.left.value >= day.right.value - 2f ||
            day.left.value >= grid.right.value - 2f
        return overlapVertically && apartHorizontally
    }

    /** One above the other: they share the same horizontal band and do not overlap vertically. */
    private fun stacked(): Boolean {
        val (grid, day) = rects()
        return day.top.value >= grid.bottom.value - 2f
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w1000dp-h800dp-xhdpi")
    fun aTabletPutsTheDayBesideTheMonth() {
        render()
        val (grid, day) = rects()
        assertTrue("grid=$grid day=$day: not side by side", sideBySide())
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
    fun aPhoneKeepsTheDayUnderTheMonth() {
        render()
        val (grid, day) = rects()
        assertTrue("grid=$grid day=$day: not underneath", stacked())
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w600dp-h960dp-xhdpi")
    fun theThresholdIsWhereTheSecondColumnBegins() {
        render()
        val (grid, day) = rects()
        assertTrue("600dp is where the two columns start, and grid=$grid day=$day", sideBySide())
    }

    /** The picture itself, for the one thing the geometry cannot say: whether it reads well. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w1000dp-h800dp-xhdpi")
    fun captureTheTabletMonth() {
        render()
        compose.onRoot().captureChecked("build/screenshots/month-tablet-1000.png")
    }
}
