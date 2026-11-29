package com.thomaskioko.tvmaniac.episodes.testing

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.episodes.api.EpisodeWatchesDataSource
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowBatch
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowMetadata
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowsPage

public class FakeEpisodeWatchesDataSource : EpisodeWatchesDataSource {
    override var provider: SyncProviderSource = SyncProviderSource.TRAKT
    private val watchesMap = mutableMapOf<Long, List<WatchedEpisodeEntry>>()
    private val allWatchedShowsPages = mutableMapOf<Int, WatchedShowsPage<WatchedShowBatch>>()
    private val addEpisodeWatchesInvocations = mutableListOf<List<WatchedEpisodeEntry>>()
    private val removeEpisodeWatchesInvocations = mutableListOf<List<WatchedEpisodeEntry>>()
    private var allWatchedShowsError: Throwable? = null
    private val showMetadataPages = mutableMapOf<Int, WatchedShowsPage<WatchedShowMetadata>>()
    private val metadataRequestPages = mutableListOf<Int>()

    public fun setShowMetadataPage(
        page: Int,
        metadata: List<WatchedShowMetadata>,
        providerShowCount: Int = metadata.size,
        pageCount: Int? = null,
    ) {
        showMetadataPages[page] = WatchedShowsPage(shows = metadata, providerShowCount = providerShowCount, pageCount = pageCount)
    }

    public fun metadataRequestPages(): List<Int> = metadataRequestPages.toList()

    override suspend fun getWatchedShowMetadata(page: Int, limit: Int): WatchedShowsPage<WatchedShowMetadata> {
        metadataRequestPages.add(page)
        return showMetadataPages[page] ?: WatchedShowsPage(shows = emptyList())
    }

    public fun setShowEpisodeWatches(showId: Long, watches: List<WatchedEpisodeEntry>) {
        watchesMap[showId] = watches
    }

    public fun setAllWatchedShowsPage(
        page: Int,
        batches: List<WatchedShowBatch>,
        providerShowCount: Int = batches.size,
        pageCount: Int? = null,
    ) {
        allWatchedShowsPages[page] = WatchedShowsPage(shows = batches, providerShowCount = providerShowCount, pageCount = pageCount)
    }

    public fun setAllWatchedShowsError(error: Throwable?) {
        allWatchedShowsError = error
    }

    public fun addEpisodeWatchesInvocations(): List<List<WatchedEpisodeEntry>> =
        addEpisodeWatchesInvocations.toList()

    public fun removeEpisodeWatchesInvocations(): List<List<WatchedEpisodeEntry>> =
        removeEpisodeWatchesInvocations.toList()

    override suspend fun getShowEpisodeWatches(showId: Long): List<WatchedEpisodeEntry> {
        return watchesMap[showId] ?: emptyList()
    }

    override suspend fun getAllWatchedShows(page: Int, limit: Int): WatchedShowsPage<WatchedShowBatch> {
        allWatchedShowsError?.let { throw it }
        return allWatchedShowsPages[page] ?: WatchedShowsPage(shows = emptyList())
    }

    override suspend fun addEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        addEpisodeWatchesInvocations.add(entries)
        return entries
    }

    override suspend fun removeEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        removeEpisodeWatchesInvocations.add(entries)
        return entries
    }
}
