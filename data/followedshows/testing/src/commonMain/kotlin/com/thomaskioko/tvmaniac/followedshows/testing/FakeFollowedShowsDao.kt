package com.thomaskioko.tvmaniac.followedshows.testing

import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

public class FakeFollowedShowsDao : FollowedShowsDao {

    private val entriesFlow = MutableStateFlow<List<FollowedShowEntry>>(emptyList())
    private var nextId = 1L

    override fun entries(): List<FollowedShowEntry> = entriesFlow.value

    override fun entriesObservable(): Flow<List<FollowedShowEntry>> = entriesFlow

    override fun syncedTmdbIds(): Set<Long> = entriesWithNoPendingAction().map { it.showId }.toSet()

    override fun observeSyncedTmdbIds(): Flow<Set<Long>> = entriesFlow.map { syncedTmdbIds() }

    override fun observeIsTracked(tmdbId: Long): Flow<Boolean> = flowOf(false)

    override fun entryWithTraktId(traktId: Long): FollowedShowEntry? =
        entriesFlow.value.find { it.traktId == traktId }

    override fun entryWithTmdbId(tmdbId: Long): FollowedShowEntry? =
        entriesFlow.value.find { it.showId == tmdbId }

    override fun traktIdForTmdbId(tmdbId: Long): Long? =
        entriesFlow.value.find { it.showId == tmdbId }?.traktId

    override fun entriesWithNoPendingAction(): List<FollowedShowEntry> =
        entriesFlow.value.filter { it.pendingAction == PendingAction.NOTHING }

    override fun entriesExcludingDeleted(): List<FollowedShowEntry> =
        entriesFlow.value.filter { it.pendingAction != PendingAction.DELETE }

    override fun entriesWithUploadPendingAction(): List<FollowedShowEntry> =
        entriesFlow.value.filter { it.pendingAction == PendingAction.UPLOAD }

    override fun entriesWithDeletePendingAction(): List<FollowedShowEntry> =
        entriesFlow.value.filter { it.pendingAction == PendingAction.DELETE }

    override fun upsert(entry: FollowedShowEntry): Long {
        val existing = entriesFlow.value.find { it.showId == entry.showId }
        val id = if (entry.id > 0) entry.id else existing?.id ?: nextId++
        val newEntry = entry.copy(id = id)

        entriesFlow.value = if (existing != null) {
            entriesFlow.value.map { if (it.showId == entry.showId) newEntry else it }
        } else {
            entriesFlow.value + newEntry
        }
        return id
    }

    override fun changePendingAction(id: Long, from: PendingAction, to: PendingAction) {
        entriesFlow.value = entriesFlow.value.map {
            if (it.id == id && it.pendingAction == from) it.copy(pendingAction = to) else it
        }
    }

    override fun deleteById(id: Long) {
        entriesFlow.value = entriesFlow.value.filter { it.id != id }
    }

    override fun deleteByIdWithPendingAction(id: Long, action: PendingAction) {
        entriesFlow.value = entriesFlow.value.filterNot { it.id == id && it.pendingAction == action }
    }

    override fun deleteByShowId(showId: Long) {
        entriesFlow.value = entriesFlow.value.filter { it.showId != showId }
    }

    override fun deleteAll() {
        entriesFlow.value = emptyList()
    }

    override fun countPendingActions(): Long =
        entriesFlow.value.count { it.pendingAction != PendingAction.NOTHING }.toLong()

    public fun setEntries(entries: List<FollowedShowEntry>) {
        entriesFlow.value = entries
        nextId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    public fun clear() {
        entriesFlow.value = emptyList()
        nextId = 1L
    }
}
