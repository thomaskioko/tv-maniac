package com.thomaskioko.tvmaniac.followedshows.api

public interface DroppedShowsDao {
    public fun getEntryWithTmdbId(tmdbId: Long): DroppedShowEntry?
    public fun hasWatchedEpisodes(tmdbId: Long): Boolean
    public fun upsert(entry: DroppedShowEntry): Long
    public fun updatePendingAction(id: Long, action: PendingAction)
    public fun deleteById(id: Long)
    public fun entriesWithUploadPendingAction(): List<DroppedShowEntry>
    public fun entriesWithDeletePendingAction(): List<DroppedShowEntry>
    public fun countPendingActions(): Long
    public fun changePendingAction(id: Long, from: PendingAction, to: PendingAction)
    public fun deleteByIdWithPendingAction(id: Long, action: PendingAction)
    public fun replaceEntriesWithNoPendingAction(entries: List<DroppedShowEntry>)
    public fun deleteAll()
}
