package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
public class ObserveEpisodeHistoryInteractor(
    private val episodeRepository: EpisodeRepository,
) : SubjectInteractor<Long, List<EpisodeWatch>>() {

    override fun createObservable(params: Long): Flow<List<EpisodeWatch>> =
        episodeRepository.observeEpisodeWatches(params)
}
