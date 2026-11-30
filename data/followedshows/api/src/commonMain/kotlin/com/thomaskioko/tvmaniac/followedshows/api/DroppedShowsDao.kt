package com.thomaskioko.tvmaniac.followedshows.api

public interface DroppedShowsDao {
    public fun getEntryWithTmdbId(tmdbId: Long): DroppedShowEntry?
    public fun hasWatchedEpisodes(tmdbId: Long): Boolean
    public fun upsert(entry: DroppedShowEntry): Long
    public fun updatePendingAction(id: Long, action: PendingAction)
    public fun deleteById(id: Long)
    public fun deleteAll()
}
