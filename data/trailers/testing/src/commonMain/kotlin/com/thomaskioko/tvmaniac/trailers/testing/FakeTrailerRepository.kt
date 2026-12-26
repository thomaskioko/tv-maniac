package com.thomaskioko.tvmaniac.trailers.testing

import com.thomaskioko.tvmaniac.data.trailers.implementation.TrailerRepository
import com.thomaskioko.tvmaniac.db.SelectByShowId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

public class FakeTrailerRepository : TrailerRepository {
    private val fetchInvocations = mutableListOf<FetchInvocation>()
    private val youtubePlayerInstalled = Channel<Boolean>(Channel.UNLIMITED)
    private var response = MutableStateFlow<List<SelectByShowId>>(emptyList())
    private var fetchTrailersError: Throwable? = null

    public suspend fun setTrailerResult(result: List<SelectByShowId>) {
        response.emit(result)
    }

    public suspend fun setYoutubePlayerInstalled(installed: Boolean) {
        youtubePlayerInstalled.send(installed)
    }

    public fun setFetchTrailersFailure(error: Throwable) {
        fetchTrailersError = error
    }

    public fun fetchInvocations(): List<FetchInvocation> = fetchInvocations.toList()

    override fun observeTrailers(showId: Long): Flow<List<SelectByShowId>> = response.asStateFlow()

    override fun isYoutubePlayerInstalled(): Flow<Boolean> = youtubePlayerInstalled.receiveAsFlow()

    override suspend fun fetchTrailers(showId: Long, forceRefresh: Boolean) {
        fetchInvocations.add(FetchInvocation(showId, forceRefresh))
        fetchTrailersError?.let { throw it }
    }

    public data class FetchInvocation(val showId: Long, val forceRefresh: Boolean)
}
