package com.shoughi.calendar

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.ui.PeriodAnchorKey
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Swiping sideways moves to the next or previous period in every view, in the direction the Arabic
 * layout runs, and it agrees with the arrows: in Arabic the previous control sits on the right
 * pointing right and the next control on the left pointing left, so a rightward swipe goes forward
 * and a leftward swipe goes back, exactly as the arrows on the opposite edges do.
 */
@RunWith(AndroidJUnit4::class)
class SwipeNavigationInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun anchor(tag: String): LocalDate =
        LocalDate.parse(compose.onNodeWithTag(tag).fetchSemanticsNode().config[PeriodAnchorKey])

    private fun awaitAnchor(tag: String, previous: LocalDate): LocalDate {
        compose.waitUntil(10_000) { anchor(tag) != previous }
        return anchor(tag)
    }

    private fun swipe(direction: String) {
        compose.onNodeWithTag("swipe-area").performTouchInput {
            if (direction == "right") swipeRight() else swipeLeft()
        }
    }

    private fun shoot(name: String) {
        compose.waitForIdle()
        androidx.core.app.NotificationManagerCompat
            .from(InstrumentationRegistry.getInstrumentation().targetContext).cancelAll()
        runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("cmd statusbar collapse").close()
        }
        Thread.sleep(1200)
        val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "evidence"
        ).apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun swipeAndArrowsMoveTheSameWayInEveryView() {
        await("month-screen")

        // Month: the next arrow and a rightward swipe both move one month forward.
        val monthStart = anchor("month-title")
        compose.onNodeWithTag("month-next").performClick()
        val monthAfterArrow = awaitAnchor("month-title", monthStart)
        assertEquals(monthStart.plusMonths(1), monthAfterArrow)

        swipe("right")
        val monthAfterSwipe = awaitAnchor("month-title", monthAfterArrow)
        assertEquals(monthAfterArrow.plusMonths(1), monthAfterSwipe)

        swipe("left")
        assertEquals(monthAfterArrow, awaitAnchor("month-title", monthAfterSwipe))

        // Week: forward is seven days, by arrow and by swipe.
        compose.onNodeWithTag("view-tab-1").scrollToIfPossible().performClick()
        await("week-screen")
        val weekStart = anchor("week-range")
        swipe("right")
        val weekAfterSwipe = awaitAnchor("week-range", weekStart)
        assertEquals(weekStart.plusDays(7), weekAfterSwipe)

        compose.onNodeWithTag("week-next").performClick()
        assertEquals(weekAfterSwipe.plusDays(7), awaitAnchor("week-range", weekAfterSwipe))

        compose.onNodeWithTag("week-previous").performClick()
        assertEquals(weekAfterSwipe, awaitAnchor("week-range", weekAfterSwipe.plusDays(7)))

        swipe("left")
        assertEquals(weekStart, awaitAnchor("week-range", weekAfterSwipe))
        shoot("swipe-week.png")

        // Day: one day either way, and the two controls agree.
        compose.onNodeWithTag("view-tab-2").scrollToIfPossible().performClick()
        await("day-screen")
        val day = anchor("day-date")
        swipe("right")
        val dayAfterSwipe = awaitAnchor("day-date", day)
        assertEquals(day.plusDays(1), dayAfterSwipe)

        compose.onNodeWithTag("day-previous").performClick()
        assertEquals(day, awaitAnchor("day-date", dayAfterSwipe))

        compose.onNodeWithTag("day-next").performClick()
        assertEquals(dayAfterSwipe, awaitAnchor("day-date", day))
        shoot("swipe-day.png")
    }
}
