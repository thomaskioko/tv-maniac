package com.thomaskioko.tvmaniac.domain.ratings

import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import com.thomaskioko.tvmaniac.data.showdetails.api.ShowDetailsRepository
import dev.zacsweers.metro.Inject

@Inject
public class RefreshCommunityRatingInteractor(
    private val showDetailsRepository: ShowDetailsRepository,
    private val ratingsRepository: RatingsRepository,
) : Interactor<RefreshCommunityRatingInteractor.Param>() {

    override suspend fun doWork(params: Param) {
        showDetailsRepository.fetchShowDetailsIfMissing(id = params.showId)
        ratingsRepository.refreshCommunityRating(params.showId, params.forceRefresh)
    }

    public data class Param(
        val showId: Long,
        val forceRefresh: Boolean = false,
    )
}
