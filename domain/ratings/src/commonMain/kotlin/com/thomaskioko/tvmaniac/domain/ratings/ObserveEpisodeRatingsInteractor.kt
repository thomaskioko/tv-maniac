package com.thomaskioko.tvmaniac.domain.ratings

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Inject
public class ObserveEpisodeRatingsInteractor(
    private val ratingsRepository: RatingsRepository,
) : SubjectInteractor<List<Long>, Map<Long, Int?>>() {

    override fun createObservable(params: List<Long>): Flow<Map<Long, Int?>> = if (params.isEmpty()) {
        flowOf(emptyMap())
    } else {
        combine(params.map { id -> ratingsRepository.observeEpisodeRating(id).map { id to it.userRating } }) { it.toMap() }
    }
}
