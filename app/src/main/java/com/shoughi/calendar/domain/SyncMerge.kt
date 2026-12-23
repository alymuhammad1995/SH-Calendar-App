package com.shoughi.calendar.domain

/**
 * What a sync should do with one event, decided without a network and without a database.
 *
 * The rule is whole-event newer-wins: whoever wrote last owns the event, and the older version is
 * replaced entirely. Merging field by field is what produces events nobody wrote - a title from the
 * phone with a time from the web - so it is not done. An edit beats a delete on the other side,
 * because losing an edit silently is worse than bringing back an event he deleted somewhere else.
 */
enum class SyncAction {
    /** Only here: send it up and remember Google's id. */
    CREATE_REMOTE,
    /** Only on Google: bring it down. */
    CREATE_LOCAL,
    /** Both changed here, Google did not: send ours. */
    PUSH,
    /** Both changed on Google, ours did not: take theirs. */
    PULL,
    /** Nothing to do: the two agree. */
    NOTHING,
    /** Deleted here, untouched there: delete on Google. */
    DELETE_REMOTE,
    /** Deleted on Google, untouched here: delete here. */
    DELETE_LOCAL,
    /** Deleted on both: forget it. */
    FORGET
}

/** One side of the comparison: what this app holds for an event, and when it last changed. */
data class SyncSide(
    val exists: Boolean,
    val modifiedAt: Long,
    /** True when the row is a deletion waiting to be sent. */
    val deleted: Boolean = false
)

object SyncMerge {

    /**
     * [lastSyncAt] is when the two sides last agreed. A side that changed after it is the side that
     * wrote last; if neither changed, nothing happens.
     */
    fun decide(local: SyncSide, remote: SyncSide, lastSyncAt: Long): SyncAction {
        if (!local.exists && !remote.exists) return SyncAction.NOTHING
        if (local.exists && !remote.exists) {
            return if (local.deleted) SyncAction.FORGET else SyncAction.CREATE_REMOTE
        }
        if (!local.exists) {
            return if (remote.deleted) SyncAction.NOTHING else SyncAction.CREATE_LOCAL
        }
        if (local.deleted && remote.deleted) return SyncAction.FORGET
        // An edit on one side and a delete on the other: the edit wins, as Google does it.
        if (local.deleted) {
            return if (remote.modifiedAt > lastSyncAt) SyncAction.PULL else SyncAction.DELETE_REMOTE
        }
        if (remote.deleted) {
            return if (local.modifiedAt > lastSyncAt) SyncAction.PUSH else SyncAction.DELETE_LOCAL
        }
        val localChanged = local.modifiedAt > lastSyncAt
        val remoteChanged = remote.modifiedAt > lastSyncAt
        return when {
            localChanged && remoteChanged -> if (local.modifiedAt >= remote.modifiedAt) SyncAction.PUSH else SyncAction.PULL
            localChanged -> SyncAction.PUSH
            remoteChanged -> SyncAction.PULL
            else -> SyncAction.NOTHING
        }
    }
}
