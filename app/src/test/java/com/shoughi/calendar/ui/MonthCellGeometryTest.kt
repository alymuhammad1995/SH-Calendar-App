package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The month cell is two numbers and a dot in a box sized by an aspect ratio, so every one of them
 * can be silently cropped by the box: the dot has already disappeared entirely once and been cut
 * to a dash another time. A screenshot shows that only if someone looks at it; these bounds say it
 * in numbers, so the cell cannot get shorter than its contents again.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MonthCellGeometryTest {

    @get:Rule
    val compose = createComposeRule()

    private val today: LocalDate = LocalDate.now()
    private val events = listOf(
        CalendarEvent(id = 1, title = "اجتماع الفريق", start = today.atTime(10, 0), durationMinutes = 60, calendarId = 1),
        CalendarEvent(id = 2, title = "دكتور", start = today.plusDays(1).atTime(17, 0), durationMinutes = 45, calendarId = 1)
    )

    private fun render(density: MonthDensity) {
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.from(today),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    density = density,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    today = today,
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.GREGORIAN,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun nodes(tag: String) =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theEventDotIsDrawnWholeAndNotCroppedByTheCell() {
        render(MonthDensity.COMPACT)
        val dots = nodes("day-marker")
        assertTrue("the two days with events have to draw a dot, got ${dots.size}", dots.size == 2)
        dots.forEach {
            // 5dp at xhdpi. Anything less means the cell is cutting the dot off.
            assertTrue("the dot is cropped: ${it.boundsInRoot}", it.boundsInRoot.height >= 9f)
            assertTrue("the dot is cropped: ${it.boundsInRoot}", it.boundsInRoot.width >= 9f)
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theTwoNumbersDoNotRunIntoEachOther() {
        render(MonthDensity.COMPACT)
        val primary = nodes("day-primary")
        val secondary = nodes("day-secondary")
        assertTrue("both numbers have to be on screen", primary.isNotEmpty() && secondary.size == primary.size)
        primary.zip(secondary).forEach { (top, bottom) ->
            assertTrue(
                "the numbers overlap: ${top.boundsInRoot} then ${bottom.boundsInRoot}",
                bottom.boundsInRoot.top >= top.boundsInRoot.bottom - 1f
            )
            // Both numbers have to be drawn at full height, not sliced by the cell edge.
            assertTrue("a number is cropped: ${top.boundsInRoot}", top.boundsInRoot.height >= 30f)
            assertTrue("a number is cropped: ${bottom.boundsInRoot}", bottom.boundsInRoot.height >= 30f)
        }
    }
}
