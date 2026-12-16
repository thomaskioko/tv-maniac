package com.thomaskioko.tvmaniac.data.rewatch.testing

import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchCoverage
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchRestore
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSession
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchSessionDao
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchStatus
import com.thomaskioko.tvmaniac.data.rewatch.api.RewatchTotals
import com.thomaskioko.tvmaniac.data.rewatch.api.UnsentRewatchEpisode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public class FakeRewatchSessionDao : RewatchSessionDao {

    public var isCleared: Boolean = false
        private set

    override fun openSession(showId: Long, startedAt: Long): Long = 0L

    override fun addEpisodeToSession(sessionId: Long, episodeId: Long, watchedAt: Long): Long = 0L

    override fun closeSession(sessionId: Long, closedAt: Long) {
    }

    override fun observeSessionsForShow(showId: Long): Flow<List<RewatchSession>> = flowOf(emptyList())

    override fun observeRewatchStatus(showId: Long): Flow<RewatchStatus> = flowOf(RewatchStatus())

    override fun openSessionForShow(showId: Long): RewatchSession? = null

    override fun sessionById(sessionId: Long): RewatchSession? = null

    override fun setProviderSessionId(sessionId: Long, providerSessionId: Long) {
    }

    override fun observeEpisodeRewatches(episodeId: Long): Flow<Long> = flowOf(0L)

    override fun removeEpisodeRewatches(episodeId: Long) {
    }

    override fun removeSeasonRewatches(showId: Long, seasonNumber: Long) {
    }

    override fun observeRewatchTotals(): Flow<RewatchTotals> = flowOf(RewatchTotals())

    override fun unsentEpisodes(): List<UnsentRewatchEpisode> = emptyList()

    override fun countUnsentEpisodes(): Long = 0L

    override fun markEpisodeSynced(rowId: Long, syncedAt: Long) {
    }

    override fun sessionCoverage(sessionId: Long): RewatchCoverage? = null

    override fun upsertProviderSession(showId: Long, providerSessionId: Long, startedAt: Long, closedAt: Long?): Long = 0L

    override fun replaceRestores(showId: Long, restores: List<RewatchRestore>) {
    }

    override fun clearRestoresExcept(showIds: List<Long>) {
    }

    override fun restoreMissingViewings(showId: Long, syncedAt: Long) {
    }

    override fun clearAll() {
        isCleared = true
    }
}
