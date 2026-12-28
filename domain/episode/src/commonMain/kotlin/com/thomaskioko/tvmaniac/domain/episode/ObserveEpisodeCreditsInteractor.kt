package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.data.cast.api.CastRepository
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
public class ObserveEpisodeCreditsInteractor(
    private val castRepository: CastRepository,
) : SubjectInteractor<Long, List<EpisodeCredit>>() {

    override fun createObservable(params: Long): Flow<List<EpisodeCredit>> =
        castRepository.observeEpisodeCredits(params)
}
