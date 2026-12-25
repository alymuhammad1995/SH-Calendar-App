package com.shoughi.calendar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events WHERE deletedAt IS NULL ORDER BY startAt")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE deletedAt IS NULL AND startAt >= :from AND startAt < :to ORDER BY startAt")
    fun observeRange(from: Long, to: Long): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE deletedAt IS NULL AND startAt >= :from ORDER BY startAt")
    suspend fun from(from: Long): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id AND deletedAt IS NULL")
    suspend fun byId(id: Long): EventEntity?

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Insert
    suspend fun insertAll(events: List<EventEntity>): List<Long>

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM events")
    suspend fun deleteAll()

    @Query("SELECT * FROM events WHERE deletedAt IS NULL ORDER BY startAt")
    suspend fun all(): List<EventEntity>

    @Query("SELECT COUNT(*) FROM events WHERE deletedAt IS NULL")
    suspend fun count(): Int

    @Query("UPDATE events SET attendees = :attendees WHERE id = :id")
    suspend fun setAttendees(id: Long, attendees: String)

    /** The travel time is its own small write: it is set from one row and read by the alarm. */
    @Query("UPDATE events SET travelMinutes = :minutes WHERE id = :id")
    suspend fun setTravel(id: Long, minutes: Int)

    @Query("UPDATE events SET until = :until WHERE id = :id")
    suspend fun setUntil(id: Long, until: String?)

    @Query("UPDATE events SET startAt = :startAt, durationMinutes = :durationMinutes WHERE id = :id")
    suspend fun updateTiming(id: Long, startAt: Long, durationMinutes: Int)

    @Query("UPDATE events SET exceptions = :exceptions WHERE id = :id")
    suspend fun updateExceptions(id: Long, exceptions: String)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: Long)

    /** Every row including the tombstones, which only the sync reads. */
    @Query("SELECT * FROM events")
    suspend fun allIncludingDeleted(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun byIdIncludingDeleted(id: Long): EventEntity?

    /** Empties one calendar, which is how birthdays are refreshed from the contacts. */
    @Query("DELETE FROM events WHERE calendarId = :calendarId")
    suspend fun deleteByCalendar(calendarId: Long)

    /** Brings a tombstone back to life, which is what an undone delete needs. */
    @Query("UPDATE events SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreTombstone(id: Long)

    @Query("UPDATE events SET deletedAt = :deletedAt, modifiedAt = :deletedAt WHERE id = :id")
    suspend fun markDeleted(id: Long, deletedAt: Long)
}
