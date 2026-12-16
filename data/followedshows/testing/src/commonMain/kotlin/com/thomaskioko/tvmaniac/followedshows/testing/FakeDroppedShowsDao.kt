package com.thomaskioko.tvmaniac.followedshows.testing

import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction

public class FakeDroppedShowsDao : DroppedShowsDao {

    private var rows: List<DroppedShowEntry> = emptyList()
    private var nextId = 1L
    private var showIdsWithWatchedEpisode: Set<Long> = emptySet()

    public fun entries(): List<DroppedShowEntry> = rows

    public fun setEntries(entries: List<DroppedShowEntry>) {
        rows = entries
        nextId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    public fun setShowIdsWithWatchedEpisode(showIds: Set<Long>) {
        showIdsWithWatchedEpisode = showIds
    }

    override fun getEntryWithTmdbId(tmdbId: Long): DroppedShowEntry? = rows.find { it.showId == tmdbId }

    override fun hasWatchedEpisodeOrContinueWatching(tmdbId: Long): Boolean = tmdbId in showIdsWithWatchedEpisode

    override fun upsert(entry: DroppedShowEntry): Long {
        val existing = rows.find { it.showId == entry.showId }
        val id = existing?.id ?: nextId++
        val newEntry = entry.copy(id = id)
        rows = if (existing != null) rows.map { if (it.showId == entry.showId) newEntry else it } else rows + newEntry
        return id
    }

    override fun updatePendingAction(id: Long, action: PendingAction) {
        rows = rows.map { if (it.id == id) it.copy(pendingAction = action) else it }
    }

    override fun entriesWithUploadPendingAction(): List<DroppedShowEntry> =
        rows.filter { it.pendingAction == PendingAction.UPLOAD }

    override fun entriesWithDeletePendingAction(): List<DroppedShowEntry> =
        rows.filter { it.pendingAction == PendingAction.DELETE }

    override fun countPendingActions(): Long = rows.count { it.pendingAction != PendingAction.NOTHING }.toLong()

    override fun changePendingAction(id: Long, from: PendingAction, to: PendingAction) {
        rows = rows.map { if (it.id == id && it.pendingAction == from) it.copy(pendingAction = to) else it }
    }

    override fun deleteByIdWithPendingAction(id: Long, action: PendingAction) {
        rows = rows.filterNot { it.id == id && it.pendingAction == action }
    }

    override fun replaceEntriesWithNoPendingAction(entries: List<DroppedShowEntry>) {
        rows = rows.filter { it.pendingAction != PendingAction.NOTHING }
        entries.forEach { entry ->
            if (rows.none { it.showId == entry.showId }) {
                rows = rows + entry.copy(id = nextId++, pendingAction = PendingAction.NOTHING)
            }
        }
    }

    override fun deleteAll() {
        rows = emptyList()
        nextId = 1L
    }
}
