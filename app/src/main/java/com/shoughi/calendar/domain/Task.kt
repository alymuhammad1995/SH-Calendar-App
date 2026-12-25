package com.shoughi.calendar.domain

import java.time.LocalDate

/** One thing to do, with a day it is due on or no day at all. */
data class Task(
    val id: Long,
    val title: String,
    val dueDate: LocalDate? = null,
    val done: Boolean = false,
    /** 0 ordinary, 1 important, 2 urgent. */
    val priority: Int = 0,
    /** The list it lives in, or empty for the plain list. */
    val listName: String = "",
    /** A task that comes back rather than ending. */
    val repeat: Recurrence = Recurrence.NONE,
    val repeatInterval: Int = 1
)

/**
 * The order a task list is read in: what is still to do first, soonest due at the top, undated last,
 * and everything finished at the bottom where it stops taking attention.
 */
object TaskList {

    fun ordered(tasks: List<Task>): List<Task> = tasks.sortedWith(
        compareBy<Task> { it.done }
            // What matters comes before what is merely soon: an urgent thing due next week is more
            // of a thing to do today than an ordinary one due tomorrow.
            .thenByDescending { it.priority }
            .thenBy { it.dueDate ?: LocalDate.MAX }
            .thenBy { it.title }
    )

    fun open(tasks: List<Task>): List<Task> = ordered(tasks).filter { !it.done }

    fun dueToday(tasks: List<Task>, today: LocalDate): List<Task> =
        ordered(tasks).filter { !it.done && it.dueDate == today }

    /** One list, or everything when the list is null. */
    fun inList(tasks: List<Task>, list: String?): List<Task> =
        if (list == null) tasks else tasks.filter { it.listName == list }

    /** How many are still open in each list, so the chips can say what is waiting. */
    fun openCounts(tasks: List<Task>): Map<String, Int> =
        tasks.filter { !it.done }.groupingBy { it.listName }.eachCount()
}
