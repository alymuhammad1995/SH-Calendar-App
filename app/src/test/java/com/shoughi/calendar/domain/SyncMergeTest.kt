package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** The conflict rule, case by case: newer whole event wins, and an edit beats a delete. */
class SyncMergeTest {

    private val synced = 1_000L
    private fun local(exists: Boolean = true, at: Long = synced, deleted: Boolean = false) =
        SyncSide(exists, at, deleted)
    private fun remote(exists: Boolean = true, at: Long = synced, deleted: Boolean = false) =
        SyncSide(exists, at, deleted)

    @Test
    fun anEventOnlyHereGoesUp() {
        assertEquals(SyncAction.CREATE_REMOTE, SyncMerge.decide(local(), remote(exists = false), synced))
    }

    @Test
    fun anEventOnlyThereComesDown() {
        assertEquals(SyncAction.CREATE_LOCAL, SyncMerge.decide(local(exists = false), remote(), synced))
    }

    @Test
    fun nothingChangedMeansNothingHappens() {
        assertEquals(SyncAction.NOTHING, SyncMerge.decide(local(), remote(), synced))
    }

    @Test
    fun aChangeHereGoesUp() {
        assertEquals(SyncAction.PUSH, SyncMerge.decide(local(at = synced + 500), remote(), synced))
    }

    @Test
    fun aChangeThereComesDown() {
        assertEquals(SyncAction.PULL, SyncMerge.decide(local(), remote(at = synced + 500), synced))
    }

    @Test
    fun theNewerOfTwoChangesWinsWhole() {
        assertEquals(SyncAction.PUSH, SyncMerge.decide(local(at = synced + 900), remote(at = synced + 500), synced))
        assertEquals(SyncAction.PULL, SyncMerge.decide(local(at = synced + 500), remote(at = synced + 900), synced))
    }

    @Test
    fun aDeleteHereGoesUpWhenGoogleDidNotTouchIt() {
        assertEquals(SyncAction.DELETE_REMOTE, SyncMerge.decide(local(deleted = true, at = synced + 10), remote(), synced))
    }

    @Test
    fun aDeleteThereComesDownWhenWeDidNotTouchIt() {
        assertEquals(SyncAction.DELETE_LOCAL, SyncMerge.decide(local(), remote(deleted = true, at = synced + 10), synced))
    }

    @Test
    fun anEditBeatsADelete() {
        // Edited here, deleted on Google: the edit goes up and the event comes back.
        assertEquals(SyncAction.PUSH, SyncMerge.decide(local(at = synced + 900), remote(deleted = true, at = synced + 100), synced))
        // Deleted here, edited on Google: Google's edit wins and the event comes down.
        assertEquals(SyncAction.PULL, SyncMerge.decide(local(deleted = true, at = synced + 100), remote(at = synced + 900), synced))
    }

    @Test
    fun deletedOnBothSidesIsForgotten() {
        assertEquals(SyncAction.FORGET, SyncMerge.decide(local(deleted = true, at = synced + 1), remote(deleted = true, at = synced + 2), synced))
    }
}
