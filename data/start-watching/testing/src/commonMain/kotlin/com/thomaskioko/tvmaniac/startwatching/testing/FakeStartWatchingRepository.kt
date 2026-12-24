package com.thomaskioko.tvmaniac.startwatching.testing

import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingRepository
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeStartWatchingRepository : StartWatchingRepository {

    public data class SyncInvocation(val forceRefresh: Boolean)

    private val startWatchingShows = MutableStateFlow<List<StartWatchingShow>>(emptyList())
    private val syncInvocations = mutableListOf<SyncInvocation>()
    private var syncError: Throwable? = null
    private var syncBehavior: (suspend () -> Unit)? = null
    private var startWatchingResult: List<StartWatchingShow> = emptyList()

    public fun setStartWatchingShows(shows: List<StartWatchingShow>) {
        startWatchingShows.value = shows
    }

    public fun setStartWatchingResult(shows: List<StartWatchingShow>) {
        startWatchingResult = shows
    }

    public fun setSyncBehavior(behavior: suspend () -> Unit) {
        syncBehavior = behavior
    }

    public fun setSyncError(error: Throwable?) {
        syncError = error
    }

    public fun syncInvocations(): List<SyncInvocation> = syncInvocations.toList()

    public fun clearInvocations() {
        syncInvocations.clear()
    }

    override fun observeStartWatching(): Flow<List<StartWatchingShow>> = startWatchingShows.asStateFlow()

    override suspend fun getStartWatching(): List<StartWatchingShow> = startWatchingResult

    override suspend fun syncWatchlist(forceRefresh: Boolean) {
        syncInvocations.add(SyncInvocation(forceRefresh = forceRefresh))
        syncBehavior?.invoke()
        syncError?.let { throw it }
    }
}
