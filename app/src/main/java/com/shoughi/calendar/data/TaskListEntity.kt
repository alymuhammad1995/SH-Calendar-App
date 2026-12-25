package com.shoughi.calendar.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A list tasks live in: work, home, the shopping he keeps meaning to do. A list is a name and nothing
 * else, because the only thing anyone does with one is put a task in it and look at it on its own.
 */
@Entity(tableName = "task_lists")
data class TaskListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)
