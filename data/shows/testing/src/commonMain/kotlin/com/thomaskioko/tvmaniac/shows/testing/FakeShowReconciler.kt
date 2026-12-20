package com.thomaskioko.tvmaniac.shows.testing

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.shows.api.ReconciliationResult
import com.thomaskioko.tvmaniac.shows.api.ShowReconciler
import com.thomaskioko.tvmaniac.shows.api.ShowResolveOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

public data class ReconcileRequest(
    val tmdbId: Long?,
    val imdbId: String?,
    val title: String?,
    val providerShowId: String?,
    val provider: SyncProviderSource,
)

public class FakeShowReconciler : ShowReconciler {

    private val outcomes = mutableMapOf<Pair<Long?, String?>, Result<ShowResolveOutcome>>()
    private val requests = MutableStateFlow<List<ReconcileRequest>>(emptyList())

    public fun setOutcome(tmdbId: Long?, imdbId: String?, outcome: Result<ShowResolveOutcome>) {
        outcomes[tmdbId to imdbId] = outcome
    }

    public fun requests(): List<ReconcileRequest> = requests.value

    override suspend fun reconcile(
        tmdbId: Long?,
        imdbId: String?,
        title: String?,
        providerShowId: String?,
        provider: SyncProviderSource,
        result: ReconciliationResult,
    ): Pair<ShowResolveOutcome, ReconciliationResult> {
        requests.update {
            it + ReconcileRequest(
                tmdbId = tmdbId,
                imdbId = imdbId,
                title = title,
                providerShowId = providerShowId,
                provider = provider,
            )
        }
        val outcome = outcomes[tmdbId to imdbId]?.getOrThrow() ?: ShowResolveOutcome.Skipped
        return outcome to result
    }
}
