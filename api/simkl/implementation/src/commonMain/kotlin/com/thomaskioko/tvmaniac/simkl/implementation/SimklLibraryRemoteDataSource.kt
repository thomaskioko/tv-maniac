package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.map
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteFollowedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.simkl.api.SimklSyncRemoteDataSource
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAddToListRequest
import com.thomaskioko.tvmaniac.simkl.api.model.SimklListShow
import com.thomaskioko.tvmaniac.simkl.api.model.SimklListStatus
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds
import com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class SimklLibraryRemoteDataSource(
    private val syncRemoteDataSource: SimklSyncRemoteDataSource,
) : LibraryRemoteDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.SIMKL

    override val isRemovingShowWhenEpisodeWatched: Boolean = false

    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> =
        syncRemoteDataSource.getAllWatchedShows()
            .map { response ->
                RemoteLibrary(
                    followedShows = response.shows
                        .filter { it.status in TRACKED_STATUSES }
                        .map { it.toRemoteFollowedShow() },
                    droppedShows = response.shows
                        .filter { it.status in DROPPED_STATUSES }
                        .mapNotNull { it.toRemoteDroppedShow() },
                )
            }

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        moveToList(shows = shows, status = SimklListStatus.PLAN_TO_WATCH)

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        moveToList(shows = shows, status = SimklListStatus.DROPPED)

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))

    private suspend fun moveToList(
        shows: List<WatchlistShowIds>,
        status: String,
    ): ApiResponse<WatchlistSyncResult> =
        syncRemoteDataSource.addToList(
            SimklAddToListRequest(
                shows = shows.map {
                    SimklListShow(
                        ids = SimklShowIds(simkl = it.simklId, tmdb = it.tmdbId.toString()),
                        to = status,
                    )
                },
            ),
        ).map { response ->
            val notFoundShows = response.notFound?.shows.orEmpty()
            WatchlistSyncResult(
                notFoundCount = notFoundShows.size,
                notFoundTmdbIds = notFoundShows.mapNotNull { notFound -> shows.tmdbIdOf(notFound.ids) }.toSet(),
            )
        }

    private companion object {
        private val TRACKED_STATUSES = setOf("plantowatch", "watching", "hold", "completed")
        private val DROPPED_STATUSES = setOf("dropped", "notinteresting")
    }
}

private fun List<WatchlistShowIds>.tmdbIdOf(ids: SimklShowIds): Long? = firstOrNull { sent ->
    sent.tmdbId == ids.tmdb?.toLongOrNull() || (ids.simkl != null && sent.simklId == ids.simkl)
}?.tmdbId

private fun SimklWatchedShow.toRemoteFollowedShow(): RemoteFollowedShow = RemoteFollowedShow(
    tmdbId = show.ids.tmdb?.toLongOrNull(),
    imdbId = show.ids.imdb,
    providerShowId = show.ids.simkl?.toString(),
    provider = SyncProviderSource.SIMKL,
    title = show.title ?: "",
    year = show.year,
    followedAt = lastWatchedAtOrEpoch(),
)

private fun SimklWatchedShow.toRemoteDroppedShow(): RemoteDroppedShow? {
    val tmdbId = show.ids.tmdb?.toLongOrNull() ?: return null
    return RemoteDroppedShow(tmdbId = tmdbId, droppedAt = lastWatchedAtOrEpoch())
}

private fun SimklWatchedShow.lastWatchedAtOrEpoch(): Instant =
    lastWatchedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Instant.fromEpochSeconds(0)
