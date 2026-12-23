package com.shoughi.calendar.data

import com.shoughi.calendar.google.SyncStore

/**
 * The database side of a sync: the rows of one calendar, written the way the rest of the app writes
 * them, with the modification stamp the merge rule reads.
 */
class RoomSyncStore(
    private val dao: EventDao,
    private val now: () -> Long = { System.currentTimeMillis() }
) : SyncStore {

    /** Tombstones included: they are how a deletion made here reaches Google. */
    override suspend fun events(calendarId: Long): List<EventEntity> =
        dao.allIncludingDeleted().filter { it.calendarId == calendarId }

    override suspend fun upsert(event: EventEntity): Long {
        // An incoming change is the row's new state, so its stamp is now, not the moment Google
        // wrote it: what matters next time is that this side changed when it took the change.
        val row = event.copy(modifiedAt = if (event.modifiedAt > 0) event.modifiedAt else now())
        return if (row.id == 0L) dao.insert(row) else {
            dao.update(row)
            row.id
        }
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setRemoteId(id: Long, remoteId: String) {
        val row = dao.byId(id) ?: return
        dao.update(row.copy(remoteId = remoteId, modifiedAt = now()))
    }
}
