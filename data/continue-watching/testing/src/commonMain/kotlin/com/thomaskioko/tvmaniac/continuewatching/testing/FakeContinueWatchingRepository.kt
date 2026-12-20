package com.thomaskioko.tvmaniac.continuewatching.testing

import com.thomaskioko.tvmaniac.continuewatching.api.ContinueWatchingEntry
import com.thomaskioko.tvmaniac.continuewatching.api.ContinueWatchingRepository
import kotlinx.coroutines.CompletableDeferred

public class FakeContinueWatchingRepository : ContinueWatchingRepository {

    public data class SyncInvocation(
        val forceRefresh: Boolean,
        val useNitro: Boolean,
    )

    private val syncInvocations = mutableListOf<SyncInvocation>()
    private var entries: List<ContinueWatchingEntry> = emptyList()
    private var deriveMembershipCount = 0
    private var syncGate: CompletableDeferred<Unit>? = null

    public fun syncInvocations(): List<SyncInvocation> = syncInvocations.toList()

    public fun deriveMembershipInvocationCount(): Int = deriveMembershipCount

    public fun clearInvocations() {
        syncInvocations.clear()
    }

    public fun setEntries(entries: List<ContinueWatchingEntry>) {
        this.entries = entries
    }

    public fun holdSyncUntil(gate: CompletableDeferred<Unit>) {
        syncGate = gate
    }

    override suspend fun sync(forceRefresh: Boolean, useNitro: Boolean) {
        syncInvocations.add(SyncInvocation(forceRefresh = forceRefresh, useNitro = useNitro))
        syncGate?.await()
    }

    override suspend fun getEntries(): List<ContinueWatchingEntry> = entries

    override suspend fun deriveMembershipFromWatchedEpisodes() {
        deriveMembershipCount++
    }
}
