package com.thomaskioko.tvmaniac.continuewatching.testing

import com.thomaskioko.tvmaniac.continuewatching.api.ContinueWatchingEntry
import com.thomaskioko.tvmaniac.continuewatching.api.ContinueWatchingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

public class FakeContinueWatchingRepository : ContinueWatchingRepository {

    public data class SyncInvocation(
        val forceRefresh: Boolean,
        val useNitro: Boolean,
    )

    private val syncInvocations = mutableListOf<SyncInvocation>()
    private var entries: List<ContinueWatchingEntry> = emptyList()
    private var deriveMembershipCount = 0
    private var syncGate: CompletableDeferred<Unit>? = null
    private var cancellationGate: CompletableDeferred<Unit>? = null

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

    public fun holdCancellationUntil(gate: CompletableDeferred<Unit>) {
        cancellationGate = gate
    }

    override suspend fun sync(forceRefresh: Boolean, useNitro: Boolean) {
        syncInvocations.add(SyncInvocation(forceRefresh = forceRefresh, useNitro = useNitro))
        try {
            syncGate?.await()
        } catch (cancelled: CancellationException) {
            cancellationGate?.let { gate -> withContext(NonCancellable) { gate.await() } }
            throw cancelled
        }
    }

    override suspend fun getEntries(): List<ContinueWatchingEntry> = entries

    override suspend fun deriveMembershipFromWatchedEpisodes() {
        deriveMembershipCount++
    }
}
