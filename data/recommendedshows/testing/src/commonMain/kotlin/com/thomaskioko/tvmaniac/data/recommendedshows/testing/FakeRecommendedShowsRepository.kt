package com.thomaskioko.tvmaniac.data.recommendedshows.testing

import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsRepository
import com.thomaskioko.tvmaniac.db.RecommendedShows
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeRecommendedShowsRepository : RecommendedShowsRepository {

    private val entityListResult = MutableStateFlow<List<RecommendedShows>>(emptyList())
    private var fetchError: Throwable? = null

    public suspend fun setObserveRecommendedShows(result: List<RecommendedShows>) {
        entityListResult.emit(result)
    }

    public fun setFetchError(error: Throwable?) {
        fetchError = error
    }

    override suspend fun fetchRecommendedShows(id: Long, forceRefresh: Boolean) {
        fetchError?.let { throw it }
    }

    override fun observeRecommendedShows(id: Long): Flow<List<RecommendedShows>> = entityListResult.asStateFlow()
}
