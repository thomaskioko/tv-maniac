package com.thomaskioko.tvmaniac.data.rewatch.testing

import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRepository
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSession
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchStatus
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchTotals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

public class FakeRewatchRepository : RewatchRepository {

    private var nextSessionId: Long = 1
    private val sessionsByShow = MutableStateFlow<Map<Long, List<RewatchSession>>>(emptyMap())
    private val rewatchesByEpisode = MutableStateFlow<Map<Long, Long>>(emptyMap())
    private val statusByShow = MutableStateFlow<Map<Long, RewatchStatus>>(emptyMap())
    private val totals = MutableStateFlow(RewatchTotals())
    private val removedSeasons = mutableListOf<Pair<Long, Long>>()
    private var supportsRewatchValue: Boolean = true
    private var rewatchSessionsSynced: Boolean = false
    private var syncException: Throwable? = null
    private var pendingRewatchesSent: Boolean = false
    private var pendingRewatchesCount: Long = 0L
    private var addEpisodeToSessionBehavior: suspend () -> Unit = {}
    private var addEpisodeToSessionUploadBehavior: suspend () -> Unit = {}
    private var openSessionForShowBehavior: suspend () -> Unit = {}
    private val sessionIdsOfAddedEpisodes = mutableListOf<Long>()
    private var canStartSession = true

    public var lastAddEpisodeSessionId: Long? = null
    public var lastAddEpisodeWatchedAt: Long? = null
        private set

    public var finishedSessionId: Long? = null
        private set

    public fun setSessionsForShow(showId: Long, sessions: List<RewatchSession>) {
        sessionsByShow.value += (showId to sessions)
    }

    public fun setRewatchesForEpisode(episodeId: Long, rewatches: Long) {
        rewatchesByEpisode.value += (episodeId to rewatches)
    }

    public fun setRewatchTotals(totals: RewatchTotals) {
        this.totals.value = totals
    }

    public fun setRewatchStatusForShow(showId: Long, status: RewatchStatus) {
        statusByShow.value += (showId to status)
    }

    public fun setSupportsRewatch(value: Boolean) {
        supportsRewatchValue = value
    }

    public fun hasSyncedRewatchSessions(): Boolean = rewatchSessionsSynced

    public fun setSyncException(exception: Throwable) {
        syncException = exception
    }

    public fun setPendingRewatchesCount(count: Long) {
        pendingRewatchesCount = count
    }

    public fun setAddEpisodeToSessionBehavior(behavior: suspend () -> Unit) {
        addEpisodeToSessionBehavior = behavior
    }

    public fun setAddEpisodeToSessionUploadBehavior(behavior: suspend () -> Unit) {
        addEpisodeToSessionUploadBehavior = behavior
    }

    public fun setOpenSessionForShowBehavior(behavior: suspend () -> Unit) {
        openSessionForShowBehavior = behavior
    }

    public fun setCanStartSession(canStart: Boolean) {
        canStartSession = canStart
    }

    public fun sessionIdsOfAddedEpisodes(): List<Long> = sessionIdsOfAddedEpisodes.toList()

    public fun hasSentPendingRewatches(): Boolean = pendingRewatchesSent

    override suspend fun startSession(showId: Long, startedAt: Long): Long? {
        if (!canStartSession) return null
        findOpenSession(showId)?.let { return it.id }
        val sessionId = nextSessionId++
        val session = RewatchSession(id = sessionId, showId = showId, startedAt = startedAt, closedAt = null)
        setSessionsForShow(showId, sessionsByShow.value[showId].orEmpty() + session)
        return sessionId
    }

    override suspend fun addEpisodeToSession(
        sessionId: Long,
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        watchedAt: Long,
        onStored: () -> Unit,
    ) {
        lastAddEpisodeSessionId = sessionId
        lastAddEpisodeWatchedAt = watchedAt
        addEpisodeToSessionBehavior()
        sessionIdsOfAddedEpisodes += sessionId
        onStored()
        addEpisodeToSessionUploadBehavior()
    }

    override suspend fun closeSession(sessionId: Long, closedAt: Long) {
        val showId = sessionsByShow.value.entries.firstOrNull { entry -> entry.value.any { it.id == sessionId } }?.key ?: return
        val updated = sessionsByShow.value[showId].orEmpty().map { session ->
            if (session.id == sessionId) session.copy(closedAt = closedAt) else session
        }
        setSessionsForShow(showId, updated)
    }

    override suspend fun finishSession(sessionId: Long, closedAt: Long) {
        finishedSessionId = sessionId
        closeSession(sessionId = sessionId, closedAt = closedAt)
    }

    override fun observeSessionsForShow(showId: Long): Flow<List<RewatchSession>> =
        sessionsByShow.asStateFlow().map { it[showId].orEmpty() }

    override fun observeRewatchStatus(showId: Long): Flow<RewatchStatus> =
        statusByShow.asStateFlow().map { it[showId] ?: RewatchStatus() }

    override suspend fun openSessionForShow(showId: Long): RewatchSession? {
        val session = findOpenSession(showId)
        openSessionForShowBehavior()
        return session
    }

    private fun findOpenSession(showId: Long): RewatchSession? =
        sessionsByShow.value[showId].orEmpty().filter { it.closedAt == null }.maxByOrNull { it.startedAt }

    override fun observeEpisodeRewatches(episodeId: Long): Flow<Long> =
        rewatchesByEpisode.asStateFlow().map { it[episodeId] ?: 0L }

    override fun observeRewatchTotals(): Flow<RewatchTotals> = totals.asStateFlow()

    override suspend fun removeEpisodeRewatches(episodeId: Long) {
        rewatchesByEpisode.value -= episodeId
    }

    override suspend fun removeSeasonRewatches(showId: Long, seasonNumber: Long) {
        removedSeasons += showId to seasonNumber
    }

    public fun removedSeasons(): List<Pair<Long, Long>> = removedSeasons.toList()

    override suspend fun supportsRewatch(): Boolean = supportsRewatchValue

    override suspend fun countPendingRewatches(): Long = pendingRewatchesCount

    override suspend fun syncPendingRewatches() {
        syncException?.let { throw it }
        pendingRewatchesSent = true
    }

    override suspend fun syncRewatchSessions() {
        rewatchSessionsSynced = true
    }
}
