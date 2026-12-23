package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.api.ShowDetailsRepository
import com.thomaskioko.tvmaniac.domain.showdetails.FetchSeasonsEpisodesInteractor.Param
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Inject
public class FetchSeasonsEpisodesInteractor(
    private val showDetailsRepository: ShowDetailsRepository,
    private val seasonDetailsRepository: SeasonDetailsRepository,
    private val watchedEpisodeSyncRepository: WatchedEpisodeSyncRepository,
    private val followedShowsRepository: FollowedShowsRepository,
    private val episodeRepository: EpisodeRepository,
    private val dispatchers: AppCoroutineDispatchers,
) : Interactor<Param>() {

    override suspend fun doWork(params: Param) {
        withContext(dispatchers.io) {
            showDetailsRepository.fetchShowDetails(id = params.id, forceRefresh = params.forceRefresh)
            if (!isTrackedOrWatched(params.id)) return@withContext

            seasonDetailsRepository.syncShowSeasonDetails(showId = params.id, forceRefresh = params.forceRefresh)
            watchedEpisodeSyncRepository.syncShowEpisodeWatches(showId = params.id, forceRefresh = params.forceRefresh)
        }
    }

    private suspend fun isTrackedOrWatched(showId: Long): Boolean =
        followedShowsRepository.observeIsTracked(showId).first() ||
            episodeRepository.observeAllSeasonsWatchProgress(showId).first().any { it.watchedCount > 0 }

    public data class Param(val id: Long, val forceRefresh: Boolean = false)
}
