package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.domain.showdetails.model.CrewMember
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEmpty

@Inject
public class ObserveCrewInteractor(
    private val castRepository: CastRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : SubjectInteractor<Long, List<CrewMember>>() {

    override fun createObservable(params: Long): Flow<List<CrewMember>> =
        castRepository.observeShowCrew(params)
            .onEmpty { emit(emptyList()) }
            .map { it.toCrewList() }
            .flowOn(dispatchers.io)
}
