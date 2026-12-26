package com.thomaskioko.tvmaniac.seasondetails.implementation

import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodesBySeasonId
import com.thomaskioko.tvmaniac.db.GetSeasonWithShowInfo
import com.thomaskioko.tvmaniac.db.SeasonImages
import com.thomaskioko.tvmaniac.episodes.api.EpisodesDao
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsDao
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasondetails.api.model.ContinueTrackingResult
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.seasondetails.api.model.SeasonDetailsWithEpisodes
import com.thomaskioko.tvmaniac.seasons.api.SeasonsRepository
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get
import kotlin.math.ceil

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultSeasonDetailsRepository(
    private val store: SeasonDetailsStore,
    private val dao: SeasonDetailsDao,
    private val episodesDao: EpisodesDao,
    private val seasonsRepository: SeasonsRepository,
    private val datastoreRepository: DatastoreRepository,
    private val requestManagerRepository: RequestManagerRepository,
    private val dateTimeProvider: DateTimeProvider,
) : SeasonDetailsRepository {

    private companion object {
        const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
        const val SEASON_SYNC_CONCURRENCY = 2
    }

    override suspend fun fetchSeasonDetails(
        param: SeasonDetailsParam,
        forceRefresh: Boolean,
    ) {
        ignoreNotFound(isIgnored = { isUnaired(param) }) { loadSeasonDetails(param, forceRefresh) }
    }

    override suspend fun syncShowSeasonDetails(
        showId: Long,
        forceRefresh: Boolean,
        refreshLatestSeason: Boolean,
    ) {
        val isCacheValid = !requestManagerRepository.isRequestExpired(
            entityId = showId,
            requestType = RequestTypeConfig.SHOW_SEASON_DETAILS_SYNC.name,
            threshold = RequestTypeConfig.SHOW_SEASON_DETAILS_SYNC.duration,
        )

        if (!forceRefresh && !refreshLatestSeason && isCacheValid) {
            return
        }

        val includeSpecials = datastoreRepository.getIncludeSpecials()
        val seasons = seasonsRepository.getSeasonsByShowId(showId, includeSpecials)

        if (seasons.isEmpty()) return

        val latestSeasonNumber = seasons.maxOf { it.season_number }
        seasons.forEach { season ->
            syncSeasonDetails(
                param = SeasonDetailsParam(
                    showId = showId,
                    seasonId = season.season_id.id,
                    seasonNumber = season.season_number,
                ),
                forceRefresh = forceRefresh ||
                    (refreshLatestSeason && season.season_number == latestSeasonNumber),
            )
        }

        requestManagerRepository.upsert(
            entityId = showId,
            requestType = RequestTypeConfig.SHOW_SEASON_DETAILS_SYNC.name,
        )
    }

    override suspend fun isShowSeasonSyncExpired(showId: Long): Boolean =
        requestManagerRepository.isRequestExpired(
            entityId = showId,
            requestType = RequestTypeConfig.SHOW_SEASON_DETAILS_SYNC.name,
            threshold = RequestTypeConfig.SHOW_SEASON_DETAILS_SYNC.duration,
        )

    override suspend fun syncPreviousSeasonsEpisodes(
        showId: Long,
        beforeSeasonNumber: Long,
        forceRefresh: Boolean,
    ) {
        val seasons = seasonsRepository.getSeasonsByShowId(showId)
        val previousSeasons = seasons.filter { it.season_number in 1..<beforeSeasonNumber }
        previousSeasons.forEach { season ->
            currentCoroutineContext().ensureActive()
            syncSeasonDetails(
                SeasonDetailsParam(
                    showId = showId,
                    seasonId = season.season_id.id,
                    seasonNumber = season.season_number,
                ),
                forceRefresh = forceRefresh,
            )
        }
    }

    private suspend fun syncSeasonDetails(param: SeasonDetailsParam, forceRefresh: Boolean) {
        ignoreNotFound { loadSeasonDetails(param, forceRefresh) }
    }

    private suspend fun loadSeasonDetails(param: SeasonDetailsParam, forceRefresh: Boolean) {
        when {
            forceRefresh -> store.fresh(param)
            else -> store.get(param)
        }
    }

    private suspend fun ignoreNotFound(
        isIgnored: suspend () -> Boolean = { true },
        load: suspend () -> Unit,
    ) {
        runCatching { load() }.onFailure { failure ->
            if (failure.toSyncError() !is SyncError.Permanent.NotFound || !isIgnored()) throw failure
        }
    }

    private suspend fun isUnaired(param: SeasonDetailsParam): Boolean {
        val season = dao.observeSeasonWithShowInfo(param.showId, param.seasonNumber).first() ?: return false
        return isUnaired(season, dao.observeEpisodesBySeasonId(season.season_id.id).first())
    }

    private fun isUnaired(season: GetSeasonWithShowInfo, episodes: List<EpisodesBySeasonId>): Boolean =
        season.episode_count == 0L && episodes.isEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeSeasonDetails(
        param: SeasonDetailsParam,
    ): Flow<SeasonDetailsWithEpisodes> =
        dao.observeSeasonWithShowInfo(param.showId, param.seasonNumber)
            .filterNotNull()
            .flatMapLatest { season ->
                dao.observeEpisodesBySeasonId(season.season_id.id)
                    .map { episodes -> mapToSeasonDetailsWithEpisodes(season, episodes) }
            }

    override fun observeSeasonImages(id: Long): Flow<List<SeasonImages>> = dao.observeSeasonImages(id)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeContinueTrackingEpisodes(
        showId: Long,
    ): Flow<ContinueTrackingResult?> =
        datastoreRepository.observeIncludeSpecials()
            .flatMapLatest { includeSpecials ->
                episodesDao.observeNextEpisodeForShow(showId, includeSpecials)
                    .flatMapLatest { nextEpisode ->
                        when {
                            nextEpisode != null -> observeContinueTrackingSeason(
                                SeasonDetailsParam(
                                    showId = showId,
                                    seasonId = nextEpisode.season_id.id,
                                    seasonNumber = nextEpisode.season_number,
                                ),
                            )
                            else -> observeLatestSeason(showId, includeSpecials)
                        }
                    }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLatestSeason(
        showId: Long,
        includeSpecials: Boolean,
    ): Flow<ContinueTrackingResult?> =
        episodesDao.observeLatestSeasonForShow(showId, includeSpecials)
            .flatMapLatest { latestSeason ->
                if (latestSeason == null) return@flatMapLatest flowOf(null)

                observeContinueTrackingSeason(
                    SeasonDetailsParam(
                        showId = showId,
                        seasonId = latestSeason.season_id.id,
                        seasonNumber = latestSeason.season_number,
                    ),
                )
            }

    private fun observeContinueTrackingSeason(param: SeasonDetailsParam): Flow<ContinueTrackingResult> =
        observeSeasonDetails(param)
            .map { seasonDetails ->
                ContinueTrackingResult(
                    episodes = seasonDetails.episodes.toImmutableList(),
                    currentSeasonNumber = seasonDetails.seasonNumber,
                    currentSeasonId = seasonDetails.seasonId,
                )
            }

    private fun mapToSeasonDetailsWithEpisodes(
        season: GetSeasonWithShowInfo,
        episodes: List<EpisodesBySeasonId>,
    ): SeasonDetailsWithEpisodes {
        val mappedEpisodes = mapEpisodes(season, episodes)

        return SeasonDetailsWithEpisodes(
            seasonId = season.season_id.id,
            name = season.season_title,
            seasonNumber = season.season_number,
            seasonOverview = season.season_overview,
            showId = season.show_id.id,
            showTitle = season.show_title,
            imageUrl = season.season_image_url,
            episodes = mappedEpisodes,
            episodeCount = mappedEpisodes.size.toLong(),
            isUnaired = isUnaired(season, episodes),
        )
    }

    private fun mapEpisodes(
        season: GetSeasonWithShowInfo,
        episodes: List<EpisodesBySeasonId>,
    ): List<EpisodeDetails> {
        val currentTime = dateTimeProvider.nowMillis()
        return episodes.map { episode ->
            val firstAired = episode.first_aired
            val hasAired = firstAired != null && firstAired <= currentTime
            val daysUntilAir = firstAired
                ?.takeIf { it > currentTime }
                ?.let { airDate -> ceilDaysBetween(currentTime, airDate) }
            EpisodeDetails(
                id = episode.episode_id.id,
                seasonId = episode.season_id.id,
                name = episode.title,
                seasonNumber = season.season_number,
                episodeNumber = episode.episode_number,
                overview = episode.overview,
                voteAverage = episode.ratings,
                voteCount = episode.vote_count,
                stillPath = episode.image_url,
                firstAired = firstAired,
                runtime = episode.runtime ?: 0,
                isWatched = episode.is_watched == 1L,
                daysUntilAir = daysUntilAir,
                hasAired = hasAired,
            )
        }
    }

    private fun ceilDaysBetween(startMillis: Long, endMillis: Long): Int {
        val millisDiff = endMillis - startMillis
        return ceil(millisDiff.toDouble() / MILLIS_PER_DAY).toInt()
    }
}
