package com.thomaskioko.trakt.service.implementation.sync

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.episodes.api.EpisodeWatchesDataSource
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowBatch
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowMetadata
import com.thomaskioko.tvmaniac.episodes.api.WatchedShowsPage
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.trakt.api.TraktEpisodeHistoryRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.TraktSyncRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSyncItems
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSyncSeason
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSyncSeasonEpisode
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSyncShow
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedShowResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class TraktEpisodeWatchesDataSource(
    private val remoteDataSource: TraktEpisodeHistoryRemoteDataSource,
    private val syncRemoteDataSource: TraktSyncRemoteDataSource,
    private val followedShowsDao: FollowedShowsDao,
) : EpisodeWatchesDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.TRAKT

    override suspend fun getShowEpisodeWatches(showId: Long): List<WatchedEpisodeEntry> {
        val traktShowId = followedShowsDao.traktIdForTmdbId(showId) ?: return emptyList()
        return when (val response = remoteDataSource.getShowEpisodeWatches(traktShowId)) {
            is ApiResponse.Success -> {
                response.body.map { entry ->
                    WatchedEpisodeEntry(
                        showId = showId,
                        episodeId = 0L,
                        seasonNumber = entry.episode.season.toLong(),
                        episodeNumber = entry.episode.number.toLong(),
                        watchedAt = WatchedDate.normalize(Instant.parse(entry.watchedAt)),
                        traktId = entry.id,
                        pendingAction = PendingAction.NOTHING,
                    )
                }
            }
            is ApiResponse.Unauthenticated -> emptyList()
            is ApiResponse.Error -> emptyList()
        }
    }

    override suspend fun getAllWatchedShows(page: Int, limit: Int): WatchedShowsPage<WatchedShowBatch> {
        val response = syncRemoteDataSource.getWatchedShows(
            page = page,
            limit = limit,
            extended = "progress",
        )
        return when (response) {
            is ApiResponse.Success -> WatchedShowsPage(
                shows = response.body.mapNotNull { it.toBatch() },
                providerShowCount = response.body.size,
                pageCount = response.pageCount,
            )
            is ApiResponse.Unauthenticated -> WatchedShowsPage(shows = emptyList())
            is ApiResponse.Error -> throw BulkWatchedShowsFetchException(
                "Bulk watched-shows fetch failed for page=$page",
            )
        }
    }

    override suspend fun getWatchedShowMetadata(page: Int, limit: Int): WatchedShowsPage<WatchedShowMetadata> {
        val response = syncRemoteDataSource.getWatchedShows(
            page = page,
            limit = limit,
            extended = "full",
        )
        return when (response) {
            is ApiResponse.Success -> WatchedShowsPage(
                shows = response.body.mapNotNull { entry ->
                    val tmdbId = entry.show.ids.tmdb ?: return@mapNotNull null
                    WatchedShowMetadata(
                        tmdbId = tmdbId,
                        runtimeMinutes = entry.show.runtime,
                        year = entry.show.year?.toString(),
                        genres = entry.show.genres?.takeIf { it.isNotEmpty() },
                    )
                },
                providerShowCount = response.body.size,
                pageCount = response.pageCount,
            )
            is ApiResponse.Unauthenticated -> WatchedShowsPage(shows = emptyList())
            is ApiResponse.Error -> WatchedShowsPage(shows = emptyList())
        }
    }

    override suspend fun addEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        val traktIds = entries.traktIdsByShow()
        val sent = entries.filter { it.showId in traktIds }
        if (sent.isEmpty()) return sent

        when (remoteDataSource.addEpisodeWatches(TraktSyncItems(shows = sent.toShowSyncItems(traktIds)))) {
            is ApiResponse.Success -> Unit
            is ApiResponse.Unauthenticated -> return emptyList()
            is ApiResponse.Error -> throw Exception("Failed to add episodes to history")
        }
        return sent
    }

    override suspend fun removeEpisodeEntries(entries: List<WatchedEpisodeEntry>): List<WatchedEpisodeEntry> {
        val traktIds = entries.traktIdsByShow()
        val sent = entries.filter { it.showId in traktIds }
        if (sent.isEmpty()) return sent

        when (remoteDataSource.removeEpisodeWatches(TraktSyncItems(shows = sent.toShowSyncItems(traktIds)))) {
            is ApiResponse.Success -> Unit
            is ApiResponse.Unauthenticated -> return emptyList()
            is ApiResponse.Error -> throw Exception("Failed to remove episodes from history")
        }
        return sent
    }

    private fun List<WatchedEpisodeEntry>.traktIdsByShow(): Map<Long, Long> =
        map { it.showId }.distinct().mapNotNull { tmdbId ->
            followedShowsDao.traktIdForTmdbId(tmdbId)?.let { traktId -> tmdbId to traktId }
        }.toMap()

    private fun List<WatchedEpisodeEntry>.toShowSyncItems(traktIds: Map<Long, Long>): List<TraktSyncShow> =
        groupBy { it.showId }.map { (tmdbId, showWatches) ->
            val traktId = traktIds.getValue(tmdbId)
            TraktSyncShow(
                ids = TraktShowIds(traktId = traktId),
                seasons = showWatches.groupBy { it.seasonNumber }.map { (seasonNumber, seasonWatches) ->
                    TraktSyncSeason(
                        number = seasonNumber,
                        episodes = seasonWatches.map { watch ->
                            TraktSyncSeasonEpisode(
                                number = watch.episodeNumber,
                                watchedAt = when {
                                    WatchedDate.isUnknown(watch.watchedAt) -> UNKNOWN_WATCHED_AT
                                    else -> watch.watchedAt.toString()
                                },
                            )
                        },
                    )
                },
            )
        }

    internal companion object {
        internal const val UNKNOWN_WATCHED_AT: String = "unknown"
    }
}

internal class BulkWatchedShowsFetchException(message: String) : Exception(message)

private fun TraktWatchedShowResponse.toBatch(): WatchedShowBatch? {
    val tmdbId = show.ids.tmdb
    val seasons = seasons ?: return null
    val episodes = seasons.flatMap { season ->
        season.episodes.mapNotNull { episode ->
            val watchedAt = episode.lastWatchedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                ?: return@mapNotNull null
            WatchedEpisodeEntry(
                showId = tmdbId ?: 0L,
                episodeId = null,
                seasonNumber = season.number,
                episodeNumber = episode.number,
                watchedAt = WatchedDate.normalize(watchedAt),
                traktId = null,
                pendingAction = PendingAction.NOTHING,
            )
        }
    }
    return WatchedShowBatch(
        tmdbId = tmdbId,
        imdbId = show.ids.imdb,
        title = show.title,
        providerShowId = show.ids.trakt.toString(),
        episodes = episodes,
        lastUpdatedAt = lastUpdatedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
        runtime = show.runtime,
    )
}
