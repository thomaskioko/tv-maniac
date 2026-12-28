package com.thomaskioko.tvmaniac.domain.people

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

@Inject
public class ObservePersonInteractor(
    private val personRepository: PersonRepository,
    private val castRepository: CastRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : SubjectInteractor<ObservePersonInteractor.Param, PersonDetails?>() {

    override fun createObservable(params: Param): Flow<PersonDetails?> =
        combine(
            personRepository.observePerson(params.personId),
            personRepository.observePersonShowCredits(params.personId),
            castRepository.observeShowCast(params.showId),
        ) { person, credits, showCast ->
            person?.toPersonDetails(credits, params.showId, showCast.firstOrNull { it.cast_id.id == params.personId })
        }
            .flowOn(dispatchers.io)

    public data class Param(
        val personId: Long,
        val showId: Long,
    )
}
