package com.shoughi.calendar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    @Query("SELECT * FROM calendars ORDER BY id")
    fun observeAll(): Flow<List<CalendarEntity>>

    @Query("SELECT * FROM calendars ORDER BY id")
    suspend fun all(): List<CalendarEntity>

    @Insert
    suspend fun insert(calendar: CalendarEntity): Long

    @Insert
    suspend fun insertAll(calendars: List<CalendarEntity>): List<Long>

    @Query("UPDATE calendars SET defaultReminderMinutes = :minutes WHERE id = :id")
    suspend fun setDefaultReminder(id: Long, minutes: Int?)

    @Query("UPDATE calendars SET soundUri = :sound WHERE id = :id")
    suspend fun setSound(id: Long, sound: String?)

    @Query("SELECT * FROM calendars WHERE id = :id")
    suspend fun byId(id: Long): CalendarEntity?

    @Query("UPDATE calendars SET name = :to WHERE name = :from")
    suspend fun rename(from: String, to: String)

    @Query("DELETE FROM calendars")
    suspend fun deleteAll()

    @Query("UPDATE calendars SET visible = :visible WHERE id = :id")
    suspend fun setVisible(id: Long, visible: Boolean)

    @Query("UPDATE calendars SET colorArgb = :colorArgb WHERE id = :id")
    suspend fun setColor(id: Long, colorArgb: Long)

    @Query("UPDATE calendars SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM calendars WHERE id = :id")
    suspend fun delete(id: Long)
}
