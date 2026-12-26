package com.thomaskioko.tvmaniac.domain.people

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.domain.people.model.PersonDetails
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

@Inject
public class ObservePersonInteractor(
    private val personRepository: PersonRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : SubjectInteractor<Long, PersonDetails?>() {

    override fun createObservable(params: Long): Flow<PersonDetails?> =
        combine(
            personRepository.observePerson(params),
            personRepository.observePersonShowCredits(params),
        ) { person, credits -> person?.toPersonDetails(credits) }
            .flowOn(dispatchers.io)
}
