package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.recommendedshows.api.RecommendedShowsRepository
import com.thomaskioko.tvmaniac.domain.showdetails.model.Show
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

@Inject
public class ObserveRecommendedShowsInteractor(
    private val recommendedShowsRepository: RecommendedShowsRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : SubjectInteractor<Long, List<Show>>() {

    override fun createObservable(params: Long): Flow<List<Show>> =
        recommendedShowsRepository.observeRecommendedShows(params)
            .map { it.toRecommendedShowList() }
            .flowOn(dispatchers.io)
}
