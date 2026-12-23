package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

/** The order a task list is read in, and what is due today. */
class TaskListTest {

    private val today = LocalDate.of(2026, 12, 18)

    private val tasks = listOf(
        Task(1, "متأخرة", dueDate = LocalDate.of(2026, 12, 10)),
        Task(2, "بلا موعد", dueDate = null),
        Task(3, "اليوم", dueDate = today),
        Task(4, "منتهية", dueDate = today, done = true),
        Task(5, "غداً", dueDate = today.plusDays(1))
    )

    @Test
    fun whatIsStillToDoComesBeforeWhatIsDone() {
        assertEquals(4L, TaskList.ordered(tasks).last().id)
    }

    @Test
    fun theSoonestDueComesFirstAndUndatedLast() {
        assertEquals(listOf(1L, 3L, 5L, 2L), TaskList.ordered(tasks).filter { !it.done }.map { it.id })
    }

    @Test
    fun onlyWhatIsDueTodayAndNotDoneIsDueToday() {
        assertEquals(listOf(3L), TaskList.dueToday(tasks, today).map { it.id })
    }

    @Test
    fun theOpenListLeavesOutWhatIsFinished() {
        assertEquals(4, TaskList.open(tasks).size)
        assertFalse(TaskList.open(tasks).any { it.done })
    }

    @Test
    fun anEmptyListIsFine() {
        assertEquals(emptyList<Task>(), TaskList.ordered(emptyList()))
        assertEquals(emptyList<Task>(), TaskList.dueToday(emptyList(), today))
    }
}
