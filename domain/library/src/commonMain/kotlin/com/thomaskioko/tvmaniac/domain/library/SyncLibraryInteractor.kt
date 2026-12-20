package com.thomaskioko.tvmaniac.domain.library

import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.library.LibraryRepository
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.api.ShowDetailsRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.syncactivity.SyncActivityInteractor
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.LIBRARY_SYNC
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.api.ActivitySyncTypes
import com.thomaskioko.tvmaniac.syncactivity.api.model.ActivityType
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError as NetworkSyncError

@Inject
@SingleIn(AppScope::class)
public class SyncLibraryInteractor(
    private val accountManager: AccountManager,
    private val libraryRepository: LibraryRepository,
    private val followedShowsRepository: FollowedShowsRepository,
    private val syncActivityInteractor: SyncActivityInteractor,
    private val syncShowMetadataInteractor: SyncShowMetadataInteractor,
    private val showMetadataSyncHelper: ShowMetadataSyncHelper,
    private val watchedEpisodeSyncRepository: WatchedEpisodeSyncRepository,
    private val rewatchRepository: RewatchRepository,
    private val showDetailsRepository: ShowDetailsRepository,
    private val syncRepository: ActivitySyncRepository,
    private val datastoreRepository: DatastoreRepository,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: AppCoroutineDispatchers,
    private val syncObserver: SyncObserver,
    private val logger: Logger,
) : Interactor<SyncLibraryInteractor.Param>() {

    private val syncMutex = Mutex()

    override suspend fun doWork(params: Param) {
        if (syncMutex.tryLock()) {
            try {
                syncLibrary(params)
            } finally {
                syncMutex.unlock()
            }
        } else if (params.forceRefresh) {
            syncMutex.withLock { syncLibrary(params) }
        } else {
            syncMutex.withLock { logger.debug(TAG, "Library sync skipped - another sync just ran") }
        }
    }

    private suspend fun syncLibrary(params: Param) {
        if (accountManager.getActiveProvider() == null) {
            logger.debug(TAG, "Library sync skipped - no active account")
            return
        }

        val needsSync = params.forceRefresh || libraryRepository.needsSync(LIBRARY_SYNC.duration)
        if (!needsSync) {
            logger.debug(TAG, "Library sync skipped - cache still valid")
            return
        }

        syncObserver.trackSync(operationId = TAG) {
            withContext(dispatchers.io) {
                syncActivityInteractor.executeSync(
                    SyncActivityInteractor.Param(forceRefresh = params.forceRefresh),
                )

                val historyImportError = runCatching {
                    watchedEpisodeSyncRepository.syncAllWatchedEpisodes(params.forceRefresh)
                }.exceptionOrNull()
                if (historyImportError is CancellationException) throw historyImportError

                try {
                    syncLibraryAndShowDetails(params, isRestoringRewatchSessions = historyImportError == null)
                } catch (error: Throwable) {
                    historyImportError?.let {
                        logger.warning(
                            tag = TAG,
                            message = "Watched episode sync failed",
                            throwable = it,
                            keys = mapOf(CrashReportKeys.SYNC to TAG),
                        )
                    }
                    throw error
                }

                historyImportError?.let { throw it }

                logger.debug(TAG, "Library sync complete")
            }
        }

        datastoreRepository.setLastSyncTimestamp(dateTimeProvider.nowMillis())
    }

    private suspend fun syncLibraryAndShowDetails(params: Param, isRestoringRewatchSessions: Boolean) {
        val watchlistChanged = params.forceRefresh ||
            syncRepository.isAheadOf(
                consumerId = ActivitySyncTypes.LIBRARY_WATCHLIST,
                activityType = ActivityType.SHOWS_WATCHLISTED,
            )

        logger.debug(TAG, "Syncing library watchlist")
        libraryRepository.syncLibrary(params.forceRefresh)

        if (isRestoringRewatchSessions) {
            rewatchRepository.syncRewatchSessions()
        }

        if (watchlistChanged) {
            val followedShows = followedShowsRepository.getFollowedShows()
            logger.debug(TAG, "Syncing ${followedShows.size} followed shows")

            var firstFailure: Throwable? = null
            try {
                for (show in followedShows) {
                    currentCoroutineContext().ensureActive()
                    if (accountManager.getActiveProvider() == null) {
                        logger.debug(TAG, "Stopping metadata fan-out - account logged out")
                        break
                    }
                    val result = runCatching {
                        if (showMetadataSyncHelper.shouldSync(show.showId)) {
                            syncShowMetadataInteractor.executeSync(
                                SyncShowMetadataInteractor.Param(
                                    showId = show.showId,
                                    forceRefresh = params.isUserInitiated,
                                    refreshLatestSeason = showMetadataSyncHelper.shouldRefreshLatestSeason(show.showId),
                                ),
                            )
                        } else {
                            logger.debug(TAG, "Skipping metadata sync for ended show ${show.showId}")
                        }
                    }
                    val failure = result.exceptionOrNull() ?: continue
                    if (failure is CancellationException) throw failure

                    logger.warning(TAG, "syncShowMetadata failed for ${show.showId}: ${failure.message}")
                    val syncError = failure.toSyncError()
                    if (syncError is NetworkSyncError.Permanent.NotFound) continue
                    if (firstFailure == null) firstFailure = failure

                    if (syncError is NetworkSyncError.Retryable) {
                        logger.warning(TAG, "Backing off metadata fan-out after retryable failure on ${show.showId}")
                        break
                    }
                }
            } catch (cancellation: CancellationException) {
                logFirstMetadataFailure(firstFailure)
                throw cancellation
            }
            logFirstMetadataFailure(firstFailure)
        } else {
            logger.debug(TAG, "Metadata fan-out skipped — watchlist activity unchanged")
        }

        backfillMissingGenres()
    }

    private fun logFirstMetadataFailure(failure: Throwable?) {
        failure?.let { syncObserver.log(SyncError.BackgroundSyncFailed(TAG, it)) }
    }

    private suspend fun backfillMissingGenres() {
        val showIds = watchedEpisodeSyncRepository.getWatchedShowsMissingGenres()
        if (showIds.isEmpty()) return

        logger.debug(TAG, "Backfilling genres for ${showIds.size} watched show(s)")

        for (showId in showIds) {
            currentCoroutineContext().ensureActive()
            if (accountManager.getActiveProvider() == null) {
                logger.debug(TAG, "Stopping genre backfill - account logged out")
                break
            }
            val result = runCatching { showDetailsRepository.fetchShowDetails(showId) }
            val failure = result.exceptionOrNull() ?: continue
            if (failure is CancellationException) throw failure

            logger.warning(TAG, "Genre backfill failed for $showId: ${failure.message}")

            if (failure.toSyncError() is NetworkSyncError.Retryable) {
                logger.warning(TAG, "Backing off genre backfill after retryable failure on $showId")
                break
            }
        }
    }

    public data class Param(
        val forceRefresh: Boolean = false,
        val isUserInitiated: Boolean = false,
    )

    private companion object {
        private const val TAG = "SyncLibraryInteractor"
        private const val LIBRARY_SYNC_CONCURRENCY = 2
    }
}
