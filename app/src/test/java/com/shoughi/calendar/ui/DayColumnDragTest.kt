package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.LaidOutEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime

/**
 * The drag gesture itself, on the JVM: a hold then a vertical drag moves the event by the number of
 * quarter hours the finger travelled, and a finger that never held is left to the scroll.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
class DayColumnDragTest {

    @get:Rule
    val compose = createComposeRule()

    private val start = LocalDateTime.of(2026, 12, 18, 9, 0)
    private val event = LaidOutEvent(1, "تمرين", start, start.plusMinutes(60), 0, 1)

    @Test
    fun aHoldThenDragMovesTheEventByQuarterHours() {
        var movedStart: LocalDateTime? = null
        var movedDuration: Int? = null
        // The moved event is fed back in, the way the screen does it: the block has to be drawn in
        // its new place, not only reported as moved.
        var current by mutableStateOf(event)
        compose.setContent {
            AppRoot(dark = false) {
                DayColumn(
                    events = listOf(current),
                    arabic = true,
                    modifier = Modifier.fillMaxSize(),
                    onEventTimeChanged = { _, newStart, duration ->
                        movedStart = newStart
                        movedDuration = duration
                        current = current.copy(start = newStart, end = newStart.plusMinutes(duration.toLong()))
                    }
                )
            }
        }
        val hourPx = with(compose.density) { 52.dp.toPx() }
        val before = compose.onAllNodesWithTag("event-block").onFirst().fetchSemanticsNode().boundsInRoot.top
        compose.onAllNodesWithTag("event-block").onFirst().performTouchInput {
            down(center)
            advanceEventTime(800)
            repeat(4) {
                moveBy(Offset(0f, hourPx / 4f))
                advanceEventTime(60)
            }
            up()
        }
        compose.waitForIdle()
        assertEquals("a move must not change the length", 60, movedDuration)
        // And the block has to be drawn an hour lower on the grid, not only reported as moved.
        val after = compose.onAllNodesWithTag("event-block").onFirst().fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "the block was drawn at $after, it should have moved from $before by about $hourPx",
            after >= before + hourPx * 0.9f
        )
        assertEquals("one hour later", start.plusHours(1), movedStart)
    }

    @Test
    fun aFingerThatMovesBeforeTheHoldIsLeftToTheScroll() {
        var moved = false
        compose.setContent {
            AppRoot(dark = false) {
                DayColumn(
                    events = listOf(event),
                    arabic = true,
                    modifier = Modifier.fillMaxSize(),
                    onEventTimeChanged = { _, _, _ -> moved = true }
                )
            }
        }
        val hourPx = with(compose.density) { 52.dp.toPx() }
        val before = compose.onAllNodesWithTag("event-block").onFirst().fetchSemanticsNode().boundsInRoot.top
        compose.onAllNodesWithTag("event-block").onFirst().performTouchInput {
            down(center)
            repeat(4) {
                moveBy(Offset(0f, hourPx / 4f))
                advanceEventTime(16)
            }
            up()
        }
        compose.waitForIdle()
        assertFalse("a gesture that never held must not move the event", moved)
    }
}
