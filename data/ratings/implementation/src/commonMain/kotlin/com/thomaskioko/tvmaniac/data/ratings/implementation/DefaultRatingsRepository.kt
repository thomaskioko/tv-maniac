package com.thomaskioko.tvmaniac.data.ratings.implementation

import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.fresh
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.get
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.api.HighestRatedShow
import com.thomaskioko.tvmaniac.data.ratings.api.ProviderMetaDao
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsDao
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRemoteDataSource
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import com.thomaskioko.tvmaniac.data.ratings.api.RemoteShowRating
import com.thomaskioko.tvmaniac.data.ratings.api.SeasonRating
import com.thomaskioko.tvmaniac.data.ratings.api.ShowRating
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.shows.api.toDbProvider
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError as NetworkSyncError

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultRatingsRepository(
    private val ratingsDao: RatingsDao,
    private val tvShowsDao: TvShowsDao,
    private val providerMetaDao: ProviderMetaDao,
    private val ratingsStore: RatingsStore,
    private val activeSource: () -> RatingsRemoteDataSource?,
    private val syncObserver: SyncObserver,
    private val dateTimeProvider: DateTimeProvider,
    private val logger: Logger,
) : RatingsRepository {

    private val syncMutex = Mutex()

    override fun observePendingRatings(): Flow<Boolean> =
        ratingsDao.observePendingRatingsCount().map { it > 0 }.distinctUntilChanged()

    override fun observeUserRatingDistribution(): Flow<Map<Int, Long>> =
        ratingsDao.observeUserRatingDistribution().distinctUntilChanged()

    override fun observeHighestRatedShows(limit: Long): Flow<List<HighestRatedShow>> =
        ratingsDao.observeHighestRatedShows(limit).distinctUntilChanged()

    override suspend fun refreshCommunityRating(showId: Long, forceRefresh: Boolean) {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return
        when {
            forceRefresh -> ratingsStore.fresh(localShowId)
            else -> ratingsStore.get(localShowId)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeShowRating(showId: Long): Flow<ShowRating> =
        tvShowsDao.observeLocalShowIdByTmdbId(showId).flatMapLatest { localShowId ->
            if (localShowId == null) flowOf(EMPTY_SHOW_RATING) else observeSavedShowRating(localShowId)
        }

    private fun observeSavedShowRating(localShowId: Long): Flow<ShowRating> {
        val communityFlow = activeSource()?.provider?.toDbProvider()
            ?.let { providerMetaDao.observeProviderRating(localShowId, it) }
            ?: flowOf(null)

        return combine(ratingsDao.observeShowRating(localShowId), communityFlow) { userEntry, community ->
            ShowRating(
                userRating = userEntry?.userRating?.toInt(),
                communityRating = community?.rating,
                communityVotes = community?.voteCount,
                pendingAction = userEntry?.pendingAction ?: PendingAction.NOTHING,
            )
        }
    }

    override suspend fun rateShow(showId: Long, rating: Int) {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return
        ratingsDao.upsertShowUserRating(
            showId = localShowId,
            userRating = rating.toLong(),
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
    }

    override suspend fun removeShowRating(showId: Long) {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return
        ratingsDao.clearShowUserRating(localShowId)
    }

    override fun observeSeasonRating(seasonId: Long): Flow<SeasonRating> =
        ratingsDao.observeSeasonRating(seasonId).map { entry ->
            SeasonRating(
                userRating = entry?.userRating?.toInt(),
                pendingAction = entry?.pendingAction ?: PendingAction.NOTHING,
            )
        }

    override suspend fun rateSeason(seasonId: Long, rating: Int) {
        ratingsDao.upsertSeasonUserRating(
            seasonId = seasonId,
            userRating = rating.toLong(),
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
    }

    override suspend fun removeSeasonRating(seasonId: Long) {
        ratingsDao.clearSeasonUserRating(seasonId)
    }

    override fun observeEpisodeRating(episodeId: Long): Flow<EpisodeRating> =
        ratingsDao.observeEpisodeRating(episodeId).map { entry ->
            EpisodeRating(
                userRating = entry?.userRating?.toInt(),
                pendingAction = entry?.pendingAction ?: PendingAction.NOTHING,
            )
        }

    override suspend fun rateEpisode(episodeId: Long, rating: Int) {
        ratingsDao.upsertEpisodeUserRating(
            episodeId = episodeId,
            userRating = rating.toLong(),
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
    }

    override suspend fun removeEpisodeRating(episodeId: Long) {
        ratingsDao.clearEpisodeUserRating(episodeId)
    }

    override suspend fun syncPendingRatings() {
        syncMutex.withLock { processPendingUploadActions() }
    }

    override suspend fun syncUserRatings() {
        syncMutex.withLock { pullUserRatings() }
    }

    private suspend fun pullUserRatings() {
        try {
            val source = activeSource() ?: return
            when (val response = source.getShowUserRatings()) {
                is ApiResponse.Success -> saveUserRatings(response.body)
                is ApiResponse.Unauthenticated -> Unit
                is ApiResponse.Error.HttpError -> logger.error(TAG, "Could not read ratings: HTTP ${response.code}")
                is ApiResponse.Error -> logger.error(TAG, "Could not read ratings: ${response::class.simpleName}")
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = throwable))
        }
    }

    private fun saveUserRatings(ratings: List<RemoteShowRating>) {
        for (rating in ratings) {
            val localShowId = tvShowsDao.getLocalShowIdByTmdbId(rating.tmdbId) ?: continue
            ratingsDao.saveRemoteShowRating(
                showId = localShowId,
                userRating = rating.userRating.toLong(),
                ratedAt = dateTimeProvider.nowMillis(),
            )
        }
    }

    private suspend fun processPendingUploadActions() {
        val failures = mutableListOf<Throwable>()
        try {
            pushPendingRatings(failures)
        } catch (cancellation: CancellationException) {
            logFirstFailure(failures)
            throw cancellation
        } catch (throwable: Throwable) {
            logger.warning(tag = TAG, message = "Could not upload ratings", throwable = throwable)
            failures.add(throwable)
        }
        logFirstFailure(failures)
    }

    private fun logFirstFailure(failures: List<Throwable>) {
        failures.firstOrNull()?.let { syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = it)) }
    }

    private suspend fun pushPendingRatings(failures: MutableList<Throwable>) {
        val source = activeSource() ?: return
        if (pushShowUploads(source, failures) == PendingRatingsOutcome.BACK_OFF) return
        if (pushShowDeletes(source, failures) == PendingRatingsOutcome.BACK_OFF) return
        if (pushSeasonUploads(source, failures) == PendingRatingsOutcome.BACK_OFF) return
        if (pushSeasonDeletes(source, failures) == PendingRatingsOutcome.BACK_OFF) return
        if (pushEpisodeUploads(source, failures) == PendingRatingsOutcome.BACK_OFF) return
        pushEpisodeDeletes(source, failures)
    }

    private suspend fun pushShowUploads(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.showRatingsWithUploadPendingAction()) {
            val tmdbId = tvShowsDao.getTmdbIdForLocalShowId(entry.showId) ?: continue
            val userRating = entry.userRating?.toInt() ?: continue

            when (val response = source.addShowRating(tmdbId, userRating)) {
                is ApiResponse.Success -> ratingsDao.updateShowRatingPendingAction(entry.showId, PendingAction.NOTHING)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "show ${entry.showId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private suspend fun pushShowDeletes(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.showRatingsWithDeletePendingAction()) {
            val tmdbId = tvShowsDao.getTmdbIdForLocalShowId(entry.showId) ?: continue

            when (val response = source.removeShowRating(tmdbId)) {
                is ApiResponse.Success -> ratingsDao.deleteShowRating(entry.showId)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "show ${entry.showId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private suspend fun pushSeasonUploads(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.seasonRatingsWithUploadPendingAction()) {
            val userRating = entry.userRating?.toInt() ?: continue

            when (val response = source.addSeasonRating(entry.seasonId, userRating)) {
                is ApiResponse.Success -> ratingsDao.updateSeasonRatingPendingAction(entry.seasonId, PendingAction.NOTHING)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "season ${entry.seasonId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private suspend fun pushSeasonDeletes(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.seasonRatingsWithDeletePendingAction()) {
            when (val response = source.removeSeasonRating(entry.seasonId)) {
                is ApiResponse.Success -> ratingsDao.deleteSeasonRating(entry.seasonId)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "season ${entry.seasonId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private suspend fun pushEpisodeUploads(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.episodeRatingsWithUploadPendingAction()) {
            val userRating = entry.userRating?.toInt() ?: continue

            when (val response = source.addEpisodeRating(entry.episodeId, userRating)) {
                is ApiResponse.Success -> ratingsDao.updateEpisodeRatingPendingAction(entry.episodeId, PendingAction.NOTHING)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "episode ${entry.episodeId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private suspend fun pushEpisodeDeletes(source: RatingsRemoteDataSource, failures: MutableList<Throwable>): PendingRatingsOutcome {
        for (entry in ratingsDao.episodeRatingsWithDeletePendingAction()) {
            when (val response = source.removeEpisodeRating(entry.episodeId)) {
                is ApiResponse.Success -> ratingsDao.deleteEpisodeRating(entry.episodeId)
                is ApiResponse.Unauthenticated -> return PendingRatingsOutcome.BACK_OFF
                is ApiResponse.Error -> {
                    recordFailure(failures = failures, subject = "episode ${entry.episodeId}", error = response)
                    if (response.isRetryable()) return PendingRatingsOutcome.BACK_OFF
                }
            }
        }
        return PendingRatingsOutcome.CONTINUE
    }

    private fun recordFailure(failures: MutableList<Throwable>, subject: String, error: ApiResponse.Error<*>) {
        val failure = error.toException()
        logger.warning(tag = TAG, message = "Could not upload rating for $subject", throwable = failure)
        failures.add(failure)
    }

    private fun ApiResponse.Error<*>.isRetryable(): Boolean = toSyncError() is NetworkSyncError.Retryable

    private enum class PendingRatingsOutcome { CONTINUE, BACK_OFF }

    private companion object {
        private const val TAG = "ratings_sync"
        private val EMPTY_SHOW_RATING = ShowRating(
            userRating = null,
            communityRating = null,
            communityVotes = null,
            pendingAction = PendingAction.NOTHING,
        )
    }
}
