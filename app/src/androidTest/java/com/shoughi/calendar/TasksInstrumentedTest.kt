package com.shoughi.calendar

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A task can be added, ticked and deleted, and each change shows on the screen. */
@RunWith(AndroidJUnit4::class)
class TasksInstrumentedTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun await(tag: String) {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    @Test
    fun aTaskCanBeAddedTickedAndDeleted() {
        await("month-screen")
        compose.onNodeWithTag("open-tasks").performClick()
        await("tasks-screen")

        val title = "مهمة اختبار"
        compose.onNodeWithTag("task-field").performTextInput(title)
        compose.onNodeWithTag("add-task").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        compose.shootDevice("tasks-device.png")
        compose.onNodeWithTag("task-check-$title").performClick()
        compose.waitUntil(10_000) {
            compose.onNodeWithTag("task-check-$title").fetchSemanticsNode().config
                .getOrNull(SemanticsProperties.ToggleableState) == ToggleableState.On
        }

        // Back on the month, the task is on the day it is due, next to the events.
        compose.backToPreviousScreen()
        await("month-screen")
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("month-task-$title").fetchSemanticsNodes().isNotEmpty()
        }
        compose.shootDevice("month-with-tasks-device.png")

        compose.onNodeWithTag("open-tasks").performClick()
        await("tasks-screen")
        compose.onNodeWithTag("task-delete-$title").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
        assertTrue("the deleted task should be gone", compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty())
    }
}
