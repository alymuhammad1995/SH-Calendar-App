package com.shoughi.calendar.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** What matters comes before what is merely soon, and a finished task stays out of the way. */
class TaskPriorityTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun task(title: String, due: LocalDate?, priority: Int = 0, done: Boolean = false) =
        Task(id = title.hashCode().toLong(), title = title, dueDate = due, done = done, priority = priority)

    @Test
    fun anUrgentTaskOutranksAnOrdinaryOneDueSooner() {
        val ordered = TaskList.ordered(
            listOf(
                task("عادي قريب", today.plusDays(1)),
                task("عاجل بعد أسبوع", today.plusDays(7), priority = 2)
            )
        )
        assertEquals("عاجل بعد أسبوع", ordered.first().title)
    }

    @Test
    fun theSamePriorityIsStillReadByItsDate() {
        val ordered = TaskList.ordered(
            listOf(
                task("بعد غد", today.plusDays(2), priority = 1),
                task("غدًا", today.plusDays(1), priority = 1)
            )
        )
        assertEquals(listOf("غدًا", "بعد غد"), ordered.map { it.title })
    }

    @Test
    fun aFinishedTaskStaysAtTheBottomWhateverItIs() {
        val ordered = TaskList.ordered(
            listOf(
                task("منتهي عاجل", today, priority = 2, done = true),
                task("عادي", today)
            )
        )
        assertEquals("عادي", ordered.first().title)
    }

    @Test
    fun aTaskWithNoDateComesAfterTheDatedOnesOfTheSamePriority() {
        val ordered = TaskList.ordered(
            listOf(
                task("بلا تاريخ", null),
                task("بتاريخ", today.plusDays(30))
            )
        )
        assertEquals("بتاريخ", ordered.first().title)
    }
}
