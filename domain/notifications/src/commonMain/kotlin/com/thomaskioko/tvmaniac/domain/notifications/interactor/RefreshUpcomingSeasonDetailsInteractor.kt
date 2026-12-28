package com.thomaskioko.tvmaniac.domain.notifications.interactor

import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.ApiRateLimiter
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.withRateLimitTracking
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasons.api.SeasonsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext

private const val SEASON_REFRESH_CONCURRENCY = 2

@Inject
@SingleIn(AppScope::class)
public class RefreshUpcomingSeasonDetailsInteractor(
    private val seasonsRepository: SeasonsRepository,
    private val seasonDetailsRepository: SeasonDetailsRepository,
    private val showMetadataSyncHelper: ShowMetadataSyncHelper,
    private val apiRateLimiter: ApiRateLimiter,
    private val dispatchers: AppCoroutineDispatchers,
) : Interactor<RefreshUpcomingSeasonDetailsInteractor.Params>() {

    override suspend fun doWork(params: Params) {
        val latestSeasons = seasonsRepository.getLatestSeasonsForFollowedShows()
            .filter { showMetadataSyncHelper.shouldSync(it.showId) }

        if (latestSeasons.isEmpty()) return

        withContext(dispatchers.io) {
            latestSeasons.forEach { season ->
                runCatching {
                    apiRateLimiter.withRateLimitTracking {
                        seasonDetailsRepository.fetchSeasonDetails(
                            param = SeasonDetailsParam(
                                showId = season.showId,
                                seasonId = season.seasonId,
                                seasonNumber = season.seasonNumber,
                            ),
                            forceRefresh = params.forceRefresh,
                        )
                    }
                }.onFailure { failure ->
                    if (failure.toSyncError() !is SyncError.Permanent.NotFound) throw failure
                }
            }
        }
    }

    public data class Params(
        val forceRefresh: Boolean = false,
    )
}
