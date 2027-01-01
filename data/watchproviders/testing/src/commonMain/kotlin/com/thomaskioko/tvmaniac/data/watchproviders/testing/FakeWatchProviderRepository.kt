package com.thomaskioko.tvmaniac.data.watchproviders.testing

import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchProviderRepository
import com.thomaskioko.tvmaniac.db.WatchProvidersByShowId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeWatchProviderRepository : WatchProviderRepository {
    private var watchProvidersResult = MutableStateFlow<List<WatchProvidersByShowId>>(emptyList())
    private val fetchInvocations = mutableListOf<FetchInvocation>()
    private var fetchError: Throwable? = null

    public data class FetchInvocation(val showId: Long, val forceRefresh: Boolean)

    public suspend fun setWatchProvidersResult(result: List<WatchProvidersByShowId>) {
        watchProvidersResult.emit(result)
    }

    public fun setFetchError(error: Throwable?) {
        fetchError = error
    }

    public fun fetchInvocations(): List<FetchInvocation> = fetchInvocations.toList()

    public fun clearFetchInvocations() {
        fetchInvocations.clear()
    }

    override suspend fun fetchWatchProviders(showId: Long, forceRefresh: Boolean) {
        fetchInvocations.add(FetchInvocation(showId, forceRefresh))
        fetchError?.let { throw it }
    }

    override fun observeWatchProviders(
        showId: Long,
    ): Flow<List<WatchProvidersByShowId>> = watchProvidersResult.asStateFlow()
}
