package com.thomaskioko.tvmaniac.episodes.implementation

import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fresh
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.get
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.EpisodesDao
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeDao
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.MostWatchedShow
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.RecentlyWatchedEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.ShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.UpcomingEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedEpisodeRuntime
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedShowComposition
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.withContext
import kotlin.time.Duration

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultEpisodeRepository(
    private val watchedEpisodeDao: WatchedEpisodeDao,
    private val datastoreRepository: DatastoreRepository,
    private val syncRepository: WatchedEpisodeSyncRepository,
    private val episodesDao: EpisodesDao,
    private val dispatchers: AppCoroutineDispatchers,
    private val upcomingEpisodesStore: UpcomingEpisodesStore,
    private val appScopeLauncher: AppScopeLauncher,
    private val syncObserver: SyncObserver,
    private val notificationManager: NotificationManager,
) : EpisodeRepository {

    override fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?> =
        episodesDao.observeEpisodeById(episodeId)

    override fun observeEpisodeWatches(episodeId: Long): Flow<List<EpisodeWatch>> =
        watchedEpisodeDao.observeEpisodeWatches(episodeId)
            .distinctUntilChanged()

    override fun observeRecentlyWatched(limit: Long): Flow<List<RecentlyWatchedEpisode>> =
        watchedEpisodeDao.observeRecentlyWatched(limit)
            .distinctUntilChanged()

    override fun observeWatchedEpisodeRuntimes(): Flow<List<WatchedEpisodeRuntime>> =
        watchedEpisodeDao.observeWatchedAtWithRuntime()
            .distinctUntilChanged()

    override fun observeWatchedShowComposition(): Flow<List<WatchedShowComposition>> =
        watchedEpisodeDao.observeWatchedShowComposition()
            .distinctUntilChanged()

    override fun observeMostWatchedShows(limit: Long): Flow<List<MostWatchedShow>> =
        watchedEpisodeDao.observeMostWatchedShows(limit)
            .distinctUntilChanged()

    override suspend fun markEpisodeAsWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markAsWatched(
            showId = showId,
            episodeId = episodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
        appScopeLauncher.launch(TAG) { notificationManager.cancelNotification(episodeId) }

        launchSyncReporting { SyncError.MarkWatchedFailed(showId, it) }
    }

    override suspend fun updateWatchedDate(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        watchedEpisodeDao.updateWatchedDate(
            showId = showId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = getIncludeSpecials(),
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )

        launchSyncReporting { SyncError.MarkWatchedFailed(showId, it) }
    }

    override suspend fun markEpisodeAndPreviousEpisodesWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markEpisodeAndPreviousAsWatched(
            showId = showId,
            episodeId = episodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
        appScopeLauncher.launch(TAG) { notificationManager.cancelNotification(episodeId) }

        launchSyncReporting { SyncError.BatchMarkFailed(showId, it) }
    }

    override suspend fun markEpisodeAsUnwatched(showId: Long, episodeId: Long) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markAsUnwatched(
            showId = showId,
            episodeId = episodeId,
            includeSpecials = includeSpecials,
        )

        launchSyncReporting { SyncError.MarkUnwatchedFailed(showId, it) }
    }

    override fun observeSeasonWatchProgress(
        showId: Long,
        seasonNumber: Long,
    ): Flow<SeasonWatchProgress> =
        watchedEpisodeDao.observeSeasonWatchProgress(showId, seasonNumber)
            .distinctUntilChanged()

    override fun observeShowWatchProgress(showId: Long): Flow<ShowWatchProgress> =
        watchedEpisodeDao.observeShowWatchProgress(showId)
            .distinctUntilChanged()

    override fun observeAllSeasonsWatchProgress(showId: Long): Flow<List<SeasonWatchProgress>> =
        watchedEpisodeDao.observeAllSeasonsWatchProgress(showId)
            .distinctUntilChanged()

    override suspend fun markSeasonWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markSeasonAsWatched(
            showId = showId,
            seasonNumber = seasonNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
        cancelPendingSeasonNotifications(showId, seasonNumber, includePreviousSeasons = false)

        launchSyncReporting { SyncError.BatchMarkFailed(showId, it) }
    }

    override suspend fun markSeasonAndPreviousSeasonsWatched(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markSeasonAndPreviousAsWatched(
            showId = showId,
            seasonNumber = seasonNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
        cancelPendingSeasonNotifications(showId, seasonNumber, includePreviousSeasons = true)

        launchSyncReporting { SyncError.BatchMarkFailed(showId, it) }
    }

    override suspend fun markShowWatched(
        showId: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        markSeasonAndPreviousSeasonsWatched(
            showId = showId,
            seasonNumber = EpisodeRepository.ALL_SEASONS,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
        )
    }

    override suspend fun markSeasonUnwatched(showId: Long, seasonNumber: Long) {
        val includeSpecials = getIncludeSpecials()
        watchedEpisodeDao.markSeasonAsUnwatched(showId, seasonNumber, includeSpecials)

        launchSyncReporting { SyncError.MarkUnwatchedFailed(showId, it) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeUnwatchedCountInPreviousSeasons(
        showId: Long,
        seasonNumber: Long,
    ): Flow<Long> = datastoreRepository.observeIncludeSpecials()
        .flatMapLatest { includeSpecials ->
            watchedEpisodeDao.observeUnwatchedCountInPreviousSeasons(
                showId,
                seasonNumber,
                includeSpecials,
            )
        }

    override suspend fun getUpcomingEpisodesFromFollowedShows(
        limit: Duration,
    ): List<UpcomingEpisode> =
        withContext(dispatchers.io) {
            episodesDao.getUpcomingEpisodesFromFollowedShows(limit)
                .map { episode ->
                    UpcomingEpisode(
                        episodeId = episode.episode_id.id,
                        seasonId = episode.season_id.id,
                        showId = episode.show_id.id,
                        episodeNumber = episode.episode_number,
                        seasonNumber = episode.season_number,
                        title = episode.title,
                        overview = episode.overview,
                        runtime = episode.runtime,
                        imageUrl = episode.image_url,
                        firstAired = episode.first_aired,
                        showName = episode.show_name,
                        showPoster = episode.show_poster,
                    )
                }
        }

    override fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>> =
        episodesDao.observeUpcomingEpisodesOfTrackedShows()

    override suspend fun syncUpcomingEpisodes(
        startDate: String,
        days: Int,
        forceRefresh: Boolean,
    ) {
        val params = UpcomingEpisodesParams(startDate, days)
        when {
            forceRefresh -> upcomingEpisodesStore.fresh(params)
            else -> upcomingEpisodesStore.get(params)
        }
    }

    override suspend fun getShowMetadataSyncInfo(showId: Long): ShowMetadataSyncInfo? =
        episodesDao.getShowMetadataSyncInfo(showId)?.let { info ->
            ShowMetadataSyncInfo(
                status = info.status,
                metadataEpisodeCount = info.metadata_episode_count,
                localEpisodeCount = info.local_episode_count,
            )
        }

    override suspend fun getEpisodeId(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): Long? = episodesDao.getEpisodeByShowSeasonEpisodeNumber(
        showId = showId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
    )?.episode_id?.id

    override suspend fun getPreviousEpisodeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): PreviousEpisodeWatch? = watchedEpisodeDao.getPreviousEpisodeWatch(showId, seasonNumber, episodeNumber)

    override suspend fun countEpisodesToMark(
        target: WatchedDateTarget,
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        markPrevious: Boolean,
    ): Int = when (target) {
        WatchedDateTarget.SHOW -> countSeasonEpisodesToMark(showId, EpisodeRepository.ALL_SEASONS, markPrevious = true)
        WatchedDateTarget.SEASON -> countSeasonEpisodesToMark(showId, seasonNumber, markPrevious)
        WatchedDateTarget.EPISODE -> if (markPrevious) {
            watchedEpisodeDao.getUnwatchedEpisodeCountUpToEpisode(showId, seasonNumber, episodeNumber, getIncludeSpecials()).toInt()
        } else {
            1
        }
    }

    private suspend fun countSeasonEpisodesToMark(showId: Long, seasonNumber: Long, markPrevious: Boolean): Int {
        val inSeason = watchedEpisodeDao.getUnwatchedEpisodeCountInSeason(showId, seasonNumber).toInt()
        if (!markPrevious) return inSeason
        val inPreviousSeasons = watchedEpisodeDao.getUnwatchedEpisodeCountInPreviousSeasons(showId, seasonNumber, getIncludeSpecials())
        return inSeason + inPreviousSeasons.toInt()
    }

    private suspend fun getIncludeSpecials(): Boolean = datastoreRepository.getIncludeSpecials()

    private fun cancelPendingSeasonNotifications(
        showId: Long,
        seasonNumber: Long,
        includePreviousSeasons: Boolean,
    ) {
        appScopeLauncher.launch(TAG) {
            notificationManager.getPendingNotifications()
                .filter { notification ->
                    notification.showId == showId &&
                        (notification.seasonNumber == seasonNumber || (includePreviousSeasons && notification.seasonNumber < seasonNumber))
                }
                .forEach { notificationManager.cancelNotification(it.id) }
        }
    }

    /**
     * Push pending watched-episodes changes via the sync repository on a background scope. On
     * failure, publish the appropriate [SyncError] variant for subscribed presenters and rethrow
     * so [AppScopeLauncher]'s catch logs the cause. The rethrow is intentional: the launcher's
     * existing swallow-and-log keeps the background scope alive.
     */
    private fun launchSyncReporting(errorFor: (Throwable) -> SyncError) {
        appScopeLauncher.launch(TAG) {
            try {
                syncRepository.syncPendingEpisodes()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                syncObserver.log(errorFor(throwable))
                throw throwable
            }
        }
    }

    private companion object {
        private const val TAG = "EpisodeRepository"
    }
}
