package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import dev.zacsweers.metro.Inject

@Inject
public class GetMarkCountInteractor(
    private val episodeRepository: EpisodeRepository,
) {
    public suspend operator fun invoke(params: Param): Int = episodeRepository.countEpisodesToMark(
        target = params.target,
        showId = params.showId,
        seasonNumber = params.seasonNumber,
        episodeNumber = params.episodeNumber,
        markPrevious = params.markPrevious,
    )

    public data class Param(
        val target: WatchedDateTarget,
        val showId: Long,
        val seasonNumber: Long = 0,
        val episodeNumber: Long = 0,
        val markPrevious: Boolean = false,
    )
}
