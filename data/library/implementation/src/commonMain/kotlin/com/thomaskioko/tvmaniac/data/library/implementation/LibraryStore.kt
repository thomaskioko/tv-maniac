package com.thomaskioko.tvmaniac.data.library.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.library.LibraryDao
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.LibrarySortOption
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.DroppedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.LIBRARY_SYNC
import com.thomaskioko.tvmaniac.shows.api.ShowReconciler
import com.thomaskioko.tvmaniac.shows.api.ShowResolveOutcome
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncTypes
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType.EPISODES_WATCHED
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType.SHOWS_WATCHLISTED
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.Validator

@Inject
@SingleIn(AppScope::class)
public class LibraryStore(
    private val activeSource: () -> LibraryRemoteDataSource?,
    private val tmdbDataSource: TmdbShowDetailsNetworkDataSource,
    private val followedShowsDao: FollowedShowsDao,
    private val droppedShowsDao: DroppedShowsDao,
    private val libraryDao: LibraryDao,
    private val tvShowsDao: TvShowsDao,
    private val requestManagerRepository: RequestManagerRepository,
    private val syncRepository: ActivitySyncRepository,
    private val transactionRunner: DatabaseTransactionRunner,
    private val showReconciler: ShowReconciler,
    private val formatterUtil: FormatterUtil,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<LibrarySortOption, List<FollowedShowEntry>> by storeBuilder(
    fetcher = Fetcher.of { _: LibrarySortOption ->
        coroutineScope {
            val source = activeSource()
                ?: throw AuthenticationException("No active sync provider")
            val library = source.getLibrary().getOrThrow()
            val lookups = library.followedShows
                .map { watchlistShow ->
                    async {
                        val (outcome, _) = showReconciler.reconcile(
                            tmdbId = watchlistShow.tmdbId,
                            imdbId = watchlistShow.imdbId,
                            title = watchlistShow.title,
                            providerShowId = watchlistShow.providerShowId,
                            provider = watchlistShow.provider,
                        )
                        val resolvedShow = when (outcome) {
                            is ShowResolveOutcome.Resolved -> {
                                val resolvedTmdbId = outcome.tmdbId
                                when (val tmdb = tmdbDataSource.getShowDetails(resolvedTmdbId)) {
                                    is ApiResponse.Success -> ResolvedFollowedShow(
                                        tmdbId = resolvedTmdbId,
                                        followedAt = watchlistShow.followedAt,
                                        year = watchlistShow.year,
                                        title = watchlistShow.title,
                                        tmdbPosterPath = tmdb.body.posterPath,
                                        tmdbBackdropPath = tmdb.body.backdropPath,
                                    )
                                    is ApiResponse.Unauthenticated,
                                    is ApiResponse.Error,
                                    -> ResolvedFollowedShow(
                                        tmdbId = resolvedTmdbId,
                                        followedAt = watchlistShow.followedAt,
                                        year = watchlistShow.year,
                                        title = watchlistShow.title,
                                        tmdbPosterPath = null,
                                        tmdbBackdropPath = null,
                                    )
                                }
                            }
                            is ShowResolveOutcome.Skipped,
                            is ShowResolveOutcome.Failed,
                            -> null
                        }
                        outcome to resolvedShow
                    }
                }
                .awaitAll()
            LibraryPull(
                shows = lookups.mapNotNull { (_, resolvedShow) -> resolvedShow },
                droppedShows = library.droppedShows,
                isComplete = lookups.none { (outcome, _) -> outcome is ShowResolveOutcome.Failed },
                isRemovingShowWhenEpisodeWatched = source.isRemovingShowWhenEpisodeWatched,
            )
        }
    },
    sourceOfTruth = SourceOfTruth.of(
        reader = { _: LibrarySortOption -> followedShowsDao.entriesObservable() },
        writer = { _: LibrarySortOption, (response, droppedShows, isComplete, isRemovingShowWhenEpisodeWatched): LibraryPull ->
            val networkTmdbIds = response.map { it.tmdbId }.toSet()
            val droppedTmdbIds = droppedShows.map { it.tmdbId }.toSet()
            val tmdbIdsToKeep = if (isComplete && isRemovingShowWhenEpisodeWatched) {
                val isAwaitingWatchedHistory = syncRepository.isAheadOf(
                    consumerId = ActivitySyncTypes.BULK_WATCHED_EPISODES,
                    activityType = EPISODES_WATCHED,
                )
                followedShowsDao.entriesWithNoPendingAction()
                    .map { it.showId }
                    .filter { it !in networkTmdbIds && it !in droppedTmdbIds && (isAwaitingWatchedHistory || libraryDao.hasWatchedEpisode(it)) }
                    .toSet()
            } else {
                emptySet()
            }

            transactionRunner {
                val currentEntries = followedShowsDao.entriesWithNoPendingAction()
                val unfollowedTmdbIds = followedShowsDao.entriesWithDeletePendingAction().map { it.showId }.toSet()

                response.forEach { item ->
                    tvShowsDao.upsertMerging(
                        item.toTvshow(
                            posterPath = item.tmdbPosterPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                            backdropPath = item.tmdbBackdropPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                        ),
                    )

                    if (item.tmdbId !in unfollowedTmdbIds) {
                        val _ = followedShowsDao.upsert(item.toFollowedShowEntry())
                    }
                }

                droppedShowsDao.replaceEntriesWithNoPendingAction(
                    droppedShows.map { DroppedShowEntry(showId = it.tmdbId, droppedAt = it.droppedAt) },
                )

                if (isComplete) {
                    currentEntries.forEach { localEntry ->
                        if (localEntry.showId !in networkTmdbIds && localEntry.showId !in tmdbIdsToKeep) {
                            followedShowsDao.deleteById(localEntry.id)
                        }
                    }
                }
            }

            if (isComplete) {
                requestManagerRepository.upsert(
                    entityId = LIBRARY_SYNC.requestId,
                    requestType = LIBRARY_SYNC.name,
                )

                syncRepository.markSyncedTo(
                    consumerId = ActivitySyncTypes.LIBRARY_WATCHLIST,
                    activityType = SHOWS_WATCHLISTED,
                )
            }
        },
        delete = { _: LibrarySortOption -> },
        deleteAll = { },
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).validator(
    Validator.by {
        withContext(dispatchers.io) {
            requestManagerRepository.isRequestValid(
                requestType = LIBRARY_SYNC.name,
                threshold = LIBRARY_SYNC.duration,
            )
        }
    },
).build()

private data class LibraryPull(
    val shows: List<ResolvedFollowedShow>,
    val droppedShows: List<RemoteDroppedShow>,
    val isComplete: Boolean,
    val isRemovingShowWhenEpisodeWatched: Boolean,
)

private data class ResolvedFollowedShow(
    val tmdbId: Long,
    val followedAt: kotlin.time.Instant,
    val year: Int?,
    val title: String,
    val tmdbPosterPath: String?,
    val tmdbBackdropPath: String?,
)

private fun ResolvedFollowedShow.toFollowedShowEntry(): FollowedShowEntry = FollowedShowEntry(
    showId = tmdbId,
    tmdbId = tmdbId,
    followedAt = followedAt,
    pendingAction = PendingAction.NOTHING,
)

private fun ResolvedFollowedShow.toTvshow(posterPath: String?, backdropPath: String?): ShowToPersist = ShowToPersist(
    showId = null,
    tmdbId = Id<TmdbId>(tmdbId),
    name = title,
    overview = "",
    language = null,
    year = year?.toString(),
    status = null,
    ratings = 0.0,
    voteCount = 0,
    genres = null,
    posterPath = posterPath,
    backdropPath = backdropPath,
    episodeNumbers = null,
    seasonNumbers = null,
)
