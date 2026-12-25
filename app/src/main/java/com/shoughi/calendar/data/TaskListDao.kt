package com.shoughi.calendar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskListDao {

    @Query("SELECT * FROM task_lists ORDER BY id")
    fun observeAll(): Flow<List<TaskListEntity>>

    @Insert
    suspend fun insert(list: TaskListEntity): Long

    @Query("DELETE FROM task_lists WHERE id = :id")
    suspend fun delete(id: Long)
}
