package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Three events in the same hour, in the week view, where a day is about fifty dp wide.
 *
 * At that width three lanes are slivers with room for "..", so the blocks take the column instead and
 * step back a few dp each. Two things then have to hold, and both broke: the titles printed on top of
 * each other into one unreadable word, and the stepped blocks ran past their column and painted over
 * the day beside them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeekStackCaptureTest {

    @get:Rule
    val compose = createComposeRule()

    // Pinned: this test is about three events in one hour inside one column, and a real clock date
    // that fell late in the week put a fourth event in a different column and broke the assertion.
    private val today: LocalDate = LocalDate.of(2026, 12, 22)
    private val weekStart: LocalDate = today.minusDays(((today.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7).toLong())

    /** Three at nine in the morning, which is the hour the week view has to survive. */
    private val refs = listOf(
        EventRef(id = 1, title = "مراجعة", start = today.atTime(9, 0), durationMinutes = 60, calendarId = 1),
        EventRef(id = 2, title = "مقابلة", start = today.atTime(9, 0), durationMinutes = 60, calendarId = 1),
        EventRef(id = 3, title = "فطار عمل", start = today.atTime(9, 30), durationMinutes = 60, calendarId = 1),
        // No event on another day: every block drawn has to be inside today's column, and a second
        // day in the list is a second column the assertion would rightly fail on.
        EventRef(id = 4, title = "تمرين", start = today.atTime(15, 0), durationMinutes = 60, calendarId = 1)
    )

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun stackedEventsStayInsideTheirDayAndOneTitleShows() {
        compose.setContent {
            AppRoot(dark = false) {
                WeekScreenContent(
                    weekStart = weekStart,
                    today = today,
                    events = refs,
                    selectedDate = today,
                    arabic = true,
                    hijriAdjustment = 0,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/week-stacked.png")

        val dayIndex = (0..6).first { weekStart.plusDays(it.toLong()) == today }
        val column = compose.onNodeWithTag("day-column-$dayIndex").fetchSemanticsNode().boundsInRoot
        val blocks = compose.onAllNodesWithTag("event-block").fetchSemanticsNodes()
        assertTrue("the three events in the same hour should all be drawn", blocks.size >= 3)
        blocks.forEach { block ->
            val bounds = block.boundsInRoot
            assertTrue(
                "an event block starts at ${bounds.left} and ends at ${bounds.right}, outside its day column " +
                    "which runs from ${column.left} to ${column.right}",
                bounds.left >= column.left - 1f && bounds.right <= column.right + 1f
            )
        }

        // One title per stack: the block drawn last covers the ones under it, so the others must not
        // print their titles in the same place. Three titles at one point is the garbled word.
        val titles = listOf("مراجعة", "مقابلة", "فطار عمل").count { title ->
            compose.onAllNodesWithTag("event-block").fetchSemanticsNodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)
                    ?.joinToString(" ") { it.text }?.contains(title) == true
            }
        }
        assertTrue("only the top event of a stack may print its title, $titles did", titles <= 1)
    }
}
