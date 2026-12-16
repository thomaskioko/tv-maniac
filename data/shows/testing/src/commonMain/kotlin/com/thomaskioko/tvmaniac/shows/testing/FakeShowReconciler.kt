package com.thomaskioko.tvmaniac.shows.testing

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.shows.api.ReconciliationResult
import com.thomaskioko.tvmaniac.shows.api.ShowReconciler
import com.thomaskioko.tvmaniac.shows.api.ShowResolveOutcome

public data class ReconcileRequest(
    val tmdbId: Long?,
    val imdbId: String?,
    val title: String?,
    val providerShowId: String?,
    val provider: SyncProviderSource,
)

public class FakeShowReconciler : ShowReconciler {

    private val outcomes = mutableMapOf<Pair<Long?, String?>, ShowResolveOutcome>()
    private val requests = mutableListOf<ReconcileRequest>()

    public fun setOutcome(tmdbId: Long?, imdbId: String?, outcome: ShowResolveOutcome) {
        outcomes[tmdbId to imdbId] = outcome
    }

    public fun requests(): List<ReconcileRequest> = requests

    override suspend fun reconcile(
        tmdbId: Long?,
        imdbId: String?,
        title: String?,
        providerShowId: String?,
        provider: SyncProviderSource,
        result: ReconciliationResult,
    ): Pair<ShowResolveOutcome, ReconciliationResult> {
        requests += ReconcileRequest(
            tmdbId = tmdbId,
            imdbId = imdbId,
            title = title,
            providerShowId = providerShowId,
            provider = provider,
        )
        return (outcomes[tmdbId to imdbId] ?: ShowResolveOutcome.Skipped) to result
    }
}
