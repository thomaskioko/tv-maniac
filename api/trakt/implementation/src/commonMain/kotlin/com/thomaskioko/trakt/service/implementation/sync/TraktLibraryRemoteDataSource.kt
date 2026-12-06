package com.thomaskioko.trakt.service.implementation.sync

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fetchPages
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.flatMap
import com.thomaskioko.tvmaniac.core.networkutil.api.model.map
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteFollowedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.trakt.api.TRAKT_PAGE_LIMIT
import com.thomaskioko.tvmaniac.trakt.api.TraktListRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.TraktUserRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktFollowedShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenItemResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenSection
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class TraktLibraryRemoteDataSource(
    private val remoteDataSource: TraktListRemoteDataSource,
    private val userRemoteDataSource: TraktUserRemoteDataSource,
) : LibraryRemoteDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.TRAKT

    override val isRemovingShowWhenEpisodeWatched: Boolean = true

    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> =
        fetchPages(limit = TRAKT_PAGE_LIMIT) { page, limit ->
            remoteDataSource.getWatchList(sortBy = SORT_BY, sortHow = SORT_HOW, page = page, limit = limit)
        }.flatMap { followedShows ->
            fetchPages(limit = TRAKT_PAGE_LIMIT) { page, limit ->
                userRemoteDataSource.getHiddenShows(section = TraktHiddenSection.Dropped, page = page, limit = limit)
            }.map { hiddenShows ->
                RemoteLibrary(
                    followedShows = followedShows.map { it.toRemoteFollowedShow() },
                    droppedShows = hiddenShows.mapNotNull { it.toRemoteDroppedShow() },
                )
            }
        }

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        remoteDataSource.addShowsToWatchList(shows.map { it.toTraktShowIds() })
            .map {
                WatchlistSyncResult(
                    notFoundCount = it.notFound.shows.size,
                    notFoundTmdbIds = it.notFound.shows.mapNotNull { notFound -> shows.tmdbIdOf(notFound.ids) }.toSet(),
                )
            }

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        remoteDataSource.removeShowsFromWatchList(shows.map { it.toTraktShowIds() })
            .map { WatchlistSyncResult(notFoundCount = it.notFound.shows.size) }

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        val showIds = shows.map { it.toTraktShowIds() }
        return userRemoteDataSource.addHiddenShows(TraktHiddenSection.Dropped, showIds).flatMap { dropped ->
            userRemoteDataSource.addHiddenShows(TraktHiddenSection.Calendar, showIds)
                .map { WatchlistSyncResult(notFoundCount = maxOf(dropped.notFound.shows.size, it.notFound.shows.size)) }
        }
    }

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        val showIds = shows.map { it.toTraktShowIds() }
        return userRemoteDataSource.removeHiddenShows(TraktHiddenSection.Dropped, showIds).flatMap { dropped ->
            userRemoteDataSource.removeHiddenShows(TraktHiddenSection.Calendar, showIds)
                .map { WatchlistSyncResult(notFoundCount = maxOf(dropped.notFound.shows.size, it.notFound.shows.size)) }
        }
    }

    private companion object {
        private const val SORT_BY = "added"
        private const val SORT_HOW = "desc"
    }
}

private fun TraktFollowedShowResponse.toRemoteFollowedShow(): RemoteFollowedShow = RemoteFollowedShow(
    tmdbId = show.ids.tmdb,
    imdbId = show.ids.imdb,
    providerShowId = show.ids.trakt.toString(),
    provider = SyncProviderSource.TRAKT,
    title = show.title,
    year = show.year,
    followedAt = Instant.parse(listedAt),
)

private fun TraktHiddenItemResponse.toRemoteDroppedShow(): RemoteDroppedShow? {
    val tmdbId = show?.ids?.tmdb ?: return null
    return RemoteDroppedShow(tmdbId = tmdbId, droppedAt = Instant.parse(hiddenAt))
}

private fun List<WatchlistShowIds>.tmdbIdOf(ids: TraktShowIds): Long? = firstOrNull { sent ->
    sent.tmdbId == ids.tmdbId || (ids.traktId != null && sent.traktId == ids.traktId)
}?.tmdbId

private fun WatchlistShowIds.toTraktShowIds(): TraktShowIds = when (traktId) {
    null -> TraktShowIds(tmdbId = tmdbId)
    else -> TraktShowIds(traktId = traktId)
}
