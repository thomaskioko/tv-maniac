package com.thomaskioko.tvmaniac.data.rewatch.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.rewatch.api.RemoteRewatchClose
import com.thomaskioko.tvmaniac.data.rewatch.api.RemoteRewatchSession
import com.thomaskioko.tvmaniac.data.rewatch.api.RemoteRewatchSessionStatus
import com.thomaskioko.tvmaniac.data.rewatch.api.RemoteRewatchWrite
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRepository
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRestore
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSession
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSessionDao
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchStatus
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSyncProviderDataSource
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchTotals
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultRewatchRepository(
    private val rewatchSessionDao: RewatchSessionDao,
    private val tvShowsDao: TvShowsDao,
    private val activeSource: () -> RewatchSyncProviderDataSource?,
    private val syncObserver: SyncObserver,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: AppCoroutineDispatchers,
    private val logger: Logger,
) : RewatchRepository {

    private val syncMutex = Mutex()

    override suspend fun startSession(showId: Long, startedAt: Long): Long? {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return null
        return rewatchSessionDao.openSession(showId = localShowId, startedAt = startedAt)
    }

    override suspend fun addEpisodeToSession(
        sessionId: Long,
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long,
    ) {
        syncMutex.withLock {
            val rowId = rewatchSessionDao.addEpisodeToSession(sessionId = sessionId, episodeId = episodeId, watchedAt = watchedAt)
            pushRewatch(
                rowId = rowId,
                localSessionId = sessionId,
                providerShowId = showId,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                watchedAt = watchedAt,
            )?.let { syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = it)) }
            closeIfShowCovered(sessionId = sessionId, closedAt = watchedAt)
        }
    }

    override suspend fun closeSession(sessionId: Long, closedAt: Long) {
        rewatchSessionDao.closeSession(sessionId = sessionId, closedAt = closedAt)
    }

    override suspend fun finishSession(sessionId: Long, closedAt: Long) {
        val session = rewatchSessionDao.sessionById(sessionId)
        rewatchSessionDao.closeSession(sessionId = sessionId, closedAt = closedAt)

        val providerSessionId = session?.providerSessionId ?: return
        val providerShowId = tvShowsDao.getTmdbIdForLocalShowId(session.showId) ?: return

        syncMutex.withLock {
            val source = activeSource() ?: return@withLock
            try {
                val response = source.closeRewatch(
                    RemoteRewatchClose(providerShowId = providerShowId, providerSessionId = providerSessionId),
                )
                if (response is ApiResponse.Error) {
                    syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = response.toThrowable()))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = throwable))
            }
        }
    }

    override fun observeSessionsForShow(showId: Long): Flow<List<RewatchSession>> = flow {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId)
        if (localShowId == null) {
            emit(emptyList())
        } else {
            emitAll(rewatchSessionDao.observeSessionsForShow(localShowId))
        }
    }.flowOn(dispatchers.databaseRead)

    override fun observeRewatchStatus(showId: Long): Flow<RewatchStatus> = flow {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId)
        if (localShowId == null) {
            emit(RewatchStatus())
        } else {
            emitAll(rewatchSessionDao.observeRewatchStatus(localShowId))
        }
    }.flowOn(dispatchers.databaseRead)

    override suspend fun openSessionForShow(showId: Long): RewatchSession? {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return null
        return rewatchSessionDao.openSessionForShow(localShowId)
    }

    override fun observeEpisodeRewatches(episodeId: Long): Flow<Long> = rewatchSessionDao.observeEpisodeRewatches(episodeId)

    override fun observeRewatchTotals(): Flow<RewatchTotals> = rewatchSessionDao.observeRewatchTotals()

    override suspend fun removeEpisodeRewatches(episodeId: Long) {
        syncMutex.withLock { rewatchSessionDao.removeEpisodeRewatches(episodeId) }
    }

    override suspend fun removeSeasonRewatches(showId: Long, seasonNumber: Long) {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return
        syncMutex.withLock {
            rewatchSessionDao.removeSeasonRewatches(showId = localShowId, seasonNumber = seasonNumber)
        }
    }

    override suspend fun supportsRewatch(): Boolean = activeSource()?.supportsRewatch() ?: true

    override suspend fun countPendingRewatches(): Long {
        val source = activeSource() ?: return 0L
        if (!source.supportsRewatch()) return 0L
        return rewatchSessionDao.countUnsentEpisodes()
    }

    override suspend fun syncPendingRewatches() {
        syncMutex.withLock { drainUnsentEpisodes() }
    }

    override suspend fun syncRewatchSessions() {
        syncMutex.withLock {
            val source = activeSource() ?: return@withLock
            try {
                when (val response = source.readRewatchSessions()) {
                    is ApiResponse.Success -> {
                        val reportedShowIds = response.body.mapNotNull { (showId, sessions) ->
                            backfillSessions(showId = showId, sessions = sessions)
                        }
                        rewatchSessionDao.clearRestoresExcept(reportedShowIds)
                    }
                    is ApiResponse.Unauthenticated -> Unit
                    is ApiResponse.Error -> syncObserver.log(
                        SyncError.BackgroundSyncFailed(operationId = TAG, cause = response.toThrowable()),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = throwable))
            }
        }
    }

    private fun closeIfShowCovered(sessionId: Long, closedAt: Long) {
        val coverage = rewatchSessionDao.sessionCoverage(sessionId) ?: return
        if (coverage.coversShow) {
            rewatchSessionDao.closeSession(sessionId = sessionId, closedAt = closedAt)
        }
    }

    private suspend fun backfillSessions(showId: Long, sessions: List<RemoteRewatchSession>): Long? {
        val localShowId = tvShowsDao.getLocalShowIdByTmdbId(showId) ?: return null
        val restores = mutableListOf<RewatchRestore>()
        val viewingsBySessionEpisode = mutableMapOf<Triple<Long, Long, Long>, Long>()

        for (session in sessions) {
            val startedAt = session.startedAt ?: session.lastWatchedAt ?: continue
            val localSessionId = rewatchSessionDao.upsertProviderSession(
                showId = localShowId,
                providerSessionId = session.providerSessionId ?: SESSIONLESS_PROVIDER_ID,
                startedAt = startedAt,
                closedAt = when {
                    session.providerSessionId == null -> session.lastWatchedAt ?: startedAt
                    session.status == RemoteRewatchSessionStatus.ACTIVE -> null
                    else -> session.lastWatchedAt ?: startedAt
                },
            )

            for (episode in session.episodes) {
                val key = Triple(localSessionId, episode.seasonNumber, episode.episodeNumber)
                val reported = viewingsBySessionEpisode[key] ?: 0L
                for (viewing in 1..episode.viewings) {
                    restores += RewatchRestore(
                        sessionId = localSessionId,
                        seasonNumber = episode.seasonNumber,
                        episodeNumber = episode.episodeNumber,
                        watchedAt = episode.watchedAt ?: startedAt,
                        ordinal = reported + viewing,
                    )
                }
                viewingsBySessionEpisode[key] = reported + episode.viewings
            }
        }

        rewatchSessionDao.replaceRestores(showId = localShowId, restores = restores)
        rewatchSessionDao.restoreMissingViewings(showId = localShowId, syncedAt = dateTimeProvider.nowMillis())
        return localShowId
    }

    private suspend fun drainUnsentEpisodes() {
        val source = activeSource() ?: return
        if (!source.supportsRewatch()) return

        var firstFailure: Throwable? = null
        for (episode in rewatchSessionDao.unsentEpisodes()) {
            val failure = try {
                val providerShowId = tvShowsDao.getTmdbIdForLocalShowId(episode.showId) ?: continue
                pushRewatch(
                    rowId = episode.rowId,
                    localSessionId = episode.sessionId,
                    providerShowId = providerShowId,
                    seasonNumber = episode.seasonNumber,
                    episodeNumber = episode.episodeNumber,
                    watchedAt = episode.watchedAt,
                )
            } catch (cancellation: CancellationException) {
                logFirstFailure(firstFailure)
                throw cancellation
            } catch (throwable: Throwable) {
                throwable
            }
            if (failure != null) {
                val viewing = "season ${episode.seasonNumber} episode ${episode.episodeNumber}"
                logger.warning(tag = TAG, message = "Could not upload viewing of $viewing: ${failure.message}", throwable = failure)
                if (firstFailure == null) firstFailure = failure
            }
        }
        logFirstFailure(firstFailure)
    }

    private fun logFirstFailure(failure: Throwable?) {
        failure?.let { syncObserver.log(SyncError.BackgroundSyncFailed(operationId = TAG, cause = it)) }
    }

    private suspend fun pushRewatch(
        rowId: Long,
        localSessionId: Long,
        providerShowId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long,
    ): Throwable? {
        val source = activeSource() ?: return null
        return try {
            val response = source.writeRewatch(
                RemoteRewatchWrite(
                    localSessionId = localSessionId,
                    providerShowId = providerShowId,
                    providerSessionId = rewatchSessionDao.sessionById(localSessionId)?.providerSessionId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    watchedAt = watchedAt,
                ),
            )
            when (response) {
                is ApiResponse.Success -> {
                    if (!response.body.skipped) {
                        response.body.providerSessionId?.let { providerSessionId ->
                            rewatchSessionDao.setProviderSessionId(sessionId = localSessionId, providerSessionId = providerSessionId)
                        }
                        rewatchSessionDao.markEpisodeSynced(rowId = rowId, syncedAt = dateTimeProvider.nowMillis())
                    }
                    null
                }
                is ApiResponse.Unauthenticated -> null
                is ApiResponse.Error -> response.toThrowable()
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            throwable
        }
    }

    private fun ApiResponse.Error<*>.toThrowable(): Throwable = when (this) {
        is ApiResponse.Error.HttpError -> Throwable("HTTP $code: $errorMessage")
        is ApiResponse.Error.SerializationError -> Throwable("Serialization error: $errorMessage")
        is ApiResponse.Error.NetworkFailure -> Throwable("Network failure: $kind", cause)
        is ApiResponse.Error.OfflineError -> Throwable(errorMessage)
    }

    private companion object {
        private const val TAG = "rewatch_sync"
        private const val SESSIONLESS_PROVIDER_ID = -1L
    }
}
