package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
public class ObserveEpisodesToMarkCountInteractor(
    private val episodeRepository: EpisodeRepository,
) : SubjectInteractor<Long, Long>() {

    override fun createObservable(params: Long): Flow<Long> =
        episodeRepository.observeUnwatchedCountInPreviousSeasons(
            showId = params,
            seasonNumber = EpisodeRepository.ALL_SEASONS,
        )
}
