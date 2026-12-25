package com.shoughi.calendar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks")
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)

    @Query("UPDATE tasks SET listName = :list WHERE id = :id")
    suspend fun setList(id: Long, list: String)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun byId(id: Long): TaskEntity?

    /** A repeating task is ticked off by moving its day, not by staying done. */
    @Query("UPDATE tasks SET done = :done, dueDate = :dueDate WHERE id = :id")
    suspend fun setDoneAndDue(id: Long, done: Boolean, dueDate: String?)

    @Query("UPDATE tasks SET repeatRule = :rule, repeatInterval = :interval WHERE id = :id")
    suspend fun setRepeat(id: Long, rule: String, interval: Int)

    @Query("UPDATE tasks SET priority = :priority WHERE id = :id")
    suspend fun setPriority(id: Long, priority: Int)

    @Query("UPDATE tasks SET title = :title WHERE id = :id")
    suspend fun rename(id: Long, title: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}
