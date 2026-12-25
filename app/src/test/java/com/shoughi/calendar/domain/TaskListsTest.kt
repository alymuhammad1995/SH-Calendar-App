package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tasks in lists: what one list holds, and how much is still open in each. */
class TaskListsTest {

    private fun task(title: String, list: String = "", done: Boolean = false) = Task(
        id = title.hashCode().toLong(),
        title = title,
        dueDate = LocalDate.of(2026, 12, 25),
        done = done,
        listName = list
    )

    private val tasks = listOf(
        task("تقرير", list = "العمل"),
        task("فاتورة", list = "العمل", done = true),
        task("خضار", list = "البيت"),
        task("شيء", list = "")
    )

    @Test
    fun oneListHoldsOnlyItsOwnTasks() {
        // Finished ones are in the list too: they sit at the bottom of it, they do not leave it.
        assertEquals(setOf("تقرير", "فاتورة"), TaskList.inList(tasks, "العمل").map { it.title }.toSet())
        assertEquals(2, TaskList.inList(tasks, "العمل").size)
    }

    @Test
    fun noListMeansEverything() {
        assertEquals(4, TaskList.inList(tasks, null).size)
    }

    @Test
    fun theCountsAreOfWhatIsStillOpen() {
        val counts = TaskList.openCounts(tasks)
        assertEquals(1, counts["العمل"])
        assertEquals(1, counts["البيت"])
        assertEquals(1, counts[""])
    }

    @Test
    fun aListWithEverythingDoneCountsNothing() {
        val counts = TaskList.openCounts(listOf(task("فاتورة", list = "العمل", done = true)))
        assertEquals(0, counts["العمل"] ?: 0)
    }
}
