package com.thomaskioko.tvmaniac.similar.testing

import com.thomaskioko.tvmaniac.db.SimilarShows
import com.thomaskioko.tvmaniac.similar.api.SimilarShowsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeSimilarShowsRepository : SimilarShowsRepository {

    private val similarShows = MutableStateFlow<List<SimilarShows>>(emptyList())
    private val fetchInvocations = mutableListOf<FetchInvocation>()
    private var fetchError: Throwable? = null

    public suspend fun setSimilarShowsResult(result: List<SimilarShows>) {
        similarShows.emit(result)
    }

    public fun setFetchError(error: Throwable?) {
        fetchError = error
    }

    public fun fetchInvocations(): List<FetchInvocation> = fetchInvocations.toList()

    override suspend fun fetchSimilarShows(showId: Long, forceRefresh: Boolean) {
        fetchInvocations += FetchInvocation(showId = showId, forceRefresh = forceRefresh)
        fetchError?.let { throw it }
    }

    override fun observeSimilarShows(id: Long): Flow<List<SimilarShows>> = similarShows.asStateFlow()

    public data class FetchInvocation(val showId: Long, val forceRefresh: Boolean)
}
