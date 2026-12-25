package com.shoughi.calendar.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A task: something to do rather than something to attend. Due on a day, or someday. */
@Entity(tableName = "tasks", indices = [Index("done"), Index("dueDate")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** ISO date the task is due, or null when it has no date. */
    val dueDate: String? = null,
    val done: Boolean = false,
    /**
     * How much it matters: 0 ordinary, 1 important, 2 urgent. Two steps above ordinary is enough to
     * sort a day by, and a longer ladder is a ladder nobody climbs.
     */
    val priority: Int = 0,
    /** The list it belongs to, or empty for the plain list. */
    val listName: String = "",
    /** NONE, DAILY, WEEKLY, MONTHLY or YEARLY: a task that comes back rather than ends. */
    val repeatRule: String = "NONE",
    /** Every N days, weeks, months or years. */
    val repeatInterval: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)
