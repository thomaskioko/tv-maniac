package com.thomaskioko.tvmaniac.followedshows.testing

import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

public data class PendingActionChange(
    val id: Long,
    val from: PendingAction,
    val to: PendingAction,
)

public class FakeDroppedShowsDao : DroppedShowsDao {

    private val entriesByTmdbId = mutableMapOf<Long, DroppedShowEntry?>()
    private var showIdsWithWatchedEpisode: Set<Long> = emptySet()
    private var upsertedId: Long = 0L
    private var uploadEntries: List<DroppedShowEntry> = emptyList()
    private var deleteEntries: List<DroppedShowEntry> = emptyList()
    private var pendingActionCount: Long = 0L

    private val upserts = MutableStateFlow<List<DroppedShowEntry>>(emptyList())
    private val pendingActionUpdates = MutableStateFlow<List<Pair<Long, PendingAction>>>(emptyList())
    private val pendingActionChanges = MutableStateFlow<List<PendingActionChange>>(emptyList())
    private val pendingActionDeletions = MutableStateFlow<List<Pair<Long, PendingAction>>>(emptyList())
    private val replacements = MutableStateFlow<List<List<DroppedShowEntry>>>(emptyList())
    private val isDeleteAllCalled = MutableStateFlow(false)

    public fun setEntryWithTmdbId(tmdbId: Long, entry: DroppedShowEntry?) {
        entriesByTmdbId[tmdbId] = entry
    }

    public fun setShowIdsWithWatchedEpisode(showIds: Set<Long>) {
        showIdsWithWatchedEpisode = showIds
    }

    public fun setUpsertedId(id: Long) {
        upsertedId = id
    }

    public fun setEntriesWithUploadPendingAction(entries: List<DroppedShowEntry>) {
        uploadEntries = entries
    }

    public fun setEntriesWithDeletePendingAction(entries: List<DroppedShowEntry>) {
        deleteEntries = entries
    }

    public fun setPendingActionCount(count: Long) {
        pendingActionCount = count
    }

    public fun upsertedEntries(): List<DroppedShowEntry> = upserts.value

    public fun pendingActionUpdates(): List<Pair<Long, PendingAction>> = pendingActionUpdates.value

    public fun pendingActionChanges(): List<PendingActionChange> = pendingActionChanges.value

    public fun pendingActionDeletions(): List<Pair<Long, PendingAction>> = pendingActionDeletions.value

    public fun replacedEntries(): List<List<DroppedShowEntry>> = replacements.value

    public fun isDeleteAllCalled(): Boolean = isDeleteAllCalled.value

    override fun getEntryWithTmdbId(tmdbId: Long): DroppedShowEntry? = entriesByTmdbId[tmdbId]

    override fun hasWatchedEpisodeOrContinueWatching(tmdbId: Long): Boolean = tmdbId in showIdsWithWatchedEpisode

    override fun upsert(entry: DroppedShowEntry): Long {
        upserts.update { it + entry }
        return upsertedId
    }

    override fun updatePendingAction(id: Long, action: PendingAction) {
        pendingActionUpdates.update { it + (id to action) }
    }

    override fun entriesWithUploadPendingAction(): List<DroppedShowEntry> = uploadEntries

    override fun entriesWithDeletePendingAction(): List<DroppedShowEntry> = deleteEntries

    override fun countPendingActions(): Long = pendingActionCount

    override fun changePendingAction(id: Long, from: PendingAction, to: PendingAction) {
        pendingActionChanges.update { it + PendingActionChange(id = id, from = from, to = to) }
    }

    override fun deleteByIdWithPendingAction(id: Long, action: PendingAction) {
        pendingActionDeletions.update { it + (id to action) }
    }

    override fun replaceEntriesWithNoPendingAction(entries: List<DroppedShowEntry>) {
        replacements.update { it + listOf(entries) }
    }

    override fun deleteAll() {
        isDeleteAllCalled.value = true
    }
}
