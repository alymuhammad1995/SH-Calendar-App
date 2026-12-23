package com.shoughi.calendar.domain

import java.time.LocalDate

/** One thing to do, with a day it is due on or no day at all. */
data class Task(
    val id: Long,
    val title: String,
    val dueDate: LocalDate? = null,
    val done: Boolean = false
)

/**
 * The order a task list is read in: what is still to do first, soonest due at the top, undated last,
 * and everything finished at the bottom where it stops taking attention.
 */
object TaskList {

    fun ordered(tasks: List<Task>): List<Task> = tasks.sortedWith(
        compareBy<Task> { it.done }
            .thenBy { it.dueDate ?: LocalDate.MAX }
            .thenBy { it.title }
    )

    fun open(tasks: List<Task>): List<Task> = ordered(tasks).filter { !it.done }

    fun dueToday(tasks: List<Task>, today: LocalDate): List<Task> =
        ordered(tasks).filter { !it.done && it.dueDate == today }
}
