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
    val createdAt: Long = System.currentTimeMillis()
)
