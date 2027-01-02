package com.thomaskioko.tvmaniac.episodes.implementation.dao

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.GetEpisodeByShowSeasonEpisodeNumber
import com.thomaskioko.tvmaniac.db.GetShowMetadataSyncInfo
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.LatestSeasonForShow
import com.thomaskioko.tvmaniac.db.NextEpisodeForShow
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.db.UpcomingEpisodesFromFollowedShows
import com.thomaskioko.tvmaniac.db.UpcomingEpisodesOfTrackedShows
import com.thomaskioko.tvmaniac.db.WatchNumbersForShow
import com.thomaskioko.tvmaniac.db.observeForShow
import com.thomaskioko.tvmaniac.episodes.api.EpisodesDao
import com.thomaskioko.tvmaniac.episodes.api.model.TrackedShowEpisode
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import com.thomaskioko.tvmaniac.db.Episode as EpisodeCache

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultEpisodesDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatchers: AppCoroutineDispatchers,
    private val dateTimeProvider: DateTimeProvider,
) : EpisodesDao {

    private val episodeQueries
        get() = database.episodesQueries

    override fun insert(entity: EpisodeCache) {
        insert(listOf(entity))
    }

    override fun insert(list: List<EpisodeCache>) {
        database.transaction {
            list.forEach { entity ->
                episodeQueries.upsert(
                    id = entity.id,
                    season_id = entity.season_id,
                    title = entity.title,
                    overview = entity.overview,
                    runtime = entity.runtime,
                    episode_number = entity.episode_number,
                    image_url = entity.image_url,
                    show_id = entity.show_id,
                    vote_count = entity.vote_count,
                    ratings = entity.ratings,
                    first_aired = entity.first_aired,
                )
            }
            list.map { it.show_id }.distinct().forEach(::moveWatchesToCurrentNumbers)
        }
    }

    private fun moveWatchesToCurrentNumbers(showId: Id<ShowId>) {
        val watchQueries = database.watchedEpisodesQueries
        val watches = watchQueries.watchNumbersForShow(showId).executeAsList()
        val moves = movableWatches(watches)
        if (moves.isEmpty()) return

        val lowestNumber = watches.minOf { minOf(it.episode_number, it.current_episode_number) }.coerceAtMost(0L)
        moves.forEach { watch ->
            val _ = watchQueries.updateNumbers(
                seasonNumber = watch.season_number,
                episodeNumber = lowestNumber - watch.id,
                id = watch.id,
            )
        }
        moves.forEach { watch ->
            val _ = watchQueries.updateNumbers(
                seasonNumber = watch.current_season_number,
                episodeNumber = watch.current_episode_number,
                id = watch.id,
            )
        }
    }

    private tailrec fun movableWatches(
        watches: List<WatchNumbersForShow>,
        moves: List<WatchNumbersForShow> = watches.filter { it.storedNumber != it.currentNumber },
    ): List<WatchNumbersForShow> {
        val takenNumbers = (watches - moves.toSet()).map { it.storedNumber }.toSet()
        val free = moves.filter { it.currentNumber !in takenNumbers }.distinctBy { it.currentNumber }
        return if (free.size == moves.size) moves else movableWatches(watches, free)
    }

    private val WatchNumbersForShow.storedNumber: Pair<Long, Long>
        get() = season_number to episode_number

    private val WatchNumbersForShow.currentNumber: Pair<Long, Long>
        get() = current_season_number to current_episode_number

    override fun delete(id: Long) {
        episodeQueries.delete(Id(id))
    }

    override fun deleteAll() {
        database.transaction { episodeQueries.deleteAll() }
    }

    override fun observeEpisodeById(episodeId: Long): Flow<EpisodeById?> =
        episodeQueries.episodeById(Id<EpisodeId>(episodeId))
            .asFlow()
            .mapToOneOrNull(dispatchers.databaseRead)
            .catch { emit(null) }

    override suspend fun getEpisodeByShowSeasonEpisodeNumber(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): GetEpisodeByShowSeasonEpisodeNumber? = withContext(dispatchers.databaseRead) {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext null
        episodeQueries.getEpisodeByShowSeasonEpisodeNumber(
            showId = internalShowId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
        ).executeAsOneOrNull()
    }

    override suspend fun updateFirstAired(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        firstAired: Long,
    ): Unit = withContext(dispatchers.databaseWrite) {
        val resolvedShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
        episodeQueries.updateFirstAired(
            showId = resolvedShowId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            firstAired = firstAired,
        )
    }

    override fun observeUpcomingEpisodesFromFollowedShows(
        limit: Duration,
    ): Flow<List<UpcomingEpisodesFromFollowedShows>> {
        val limitMs = limit.inWholeMilliseconds
        fun query() = dateTimeProvider.nowMillis().let { now ->
            episodeQueries.upcomingEpisodesFromFollowedShows(now, now + limitMs)
        }
        return query()
            .asFlow()
            .map { query() }
            .mapToList(dispatchers.databaseRead)
    }

    override suspend fun getUpcomingEpisodesFromFollowedShows(
        limit: Duration,
    ): List<UpcomingEpisodesFromFollowedShows> = withContext(dispatchers.databaseRead) {
        val now = dateTimeProvider.nowMillis()
        val toEpoch = now + limit.inWholeMilliseconds
        episodeQueries.upcomingEpisodesFromFollowedShows(now, toEpoch).executeAsList()
    }

    override fun observeUpcomingEpisodesOfTrackedShows(): Flow<List<TrackedShowEpisode>> {
        fun query() = episodeQueries.upcomingEpisodesOfTrackedShows(dateTimeProvider.nowMillis() - 2 * DAY_MILLIS)
        return query()
            .asFlow()
            .map { query() }
            .mapToList(dispatchers.databaseRead)
            .map { episodes -> episodes.mapNotNull { it.toTrackedShowEpisode() } }
    }

    private fun UpcomingEpisodesOfTrackedShows.toTrackedShowEpisode(): TrackedShowEpisode? {
        val airDate = exact_air_time ?: first_aired ?: return null
        return TrackedShowEpisode(
            showId = show_id.id,
            showName = show_name,
            showPoster = show_poster,
            seasonNumber = season_number,
            episodeNumber = episode_number,
            airDate = airDate,
            hasAirTime = exact_air_time != null || airDate % DAY_MILLIS != 0L,
        )
    }

    override fun observeNextEpisodeForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): Flow<NextEpisodeForShow?> {
        return database.observeForShow(
            tmdbId = showId,
            context = dispatchers.databaseRead,
            valueWhenMissing = null,
        ) { internalShowId ->
            database.showsNextToWatchQueries.nextEpisodeForShow(
                showId = internalShowId,
                includeSpecials = if (includeSpecials) 1L else 0L,
            ).asFlow().mapToOneOrNull(dispatchers.databaseRead)
        }
    }

    override suspend fun getNextEpisodeForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): NextEpisodeForShow? = withContext(dispatchers.databaseRead) {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext null
        database.showsNextToWatchQueries.nextEpisodeForShow(
            showId = internalShowId,
            includeSpecials = if (includeSpecials) 1L else 0L,
        ).executeAsOneOrNull()
    }

    override fun observeLatestSeasonForShow(
        showId: Long,
        includeSpecials: Boolean,
    ): Flow<LatestSeasonForShow?> {
        return database.observeForShow(
            tmdbId = showId,
            context = dispatchers.databaseRead,
            valueWhenMissing = null,
        ) { internalShowId ->
            database.showsNextToWatchQueries.latestSeasonForShow(
                showId = internalShowId,
                includeSpecials = if (includeSpecials) 1L else 0L,
            ).asFlow().mapToOneOrNull(dispatchers.databaseRead)
        }
    }

    override suspend fun getShowMetadataSyncInfo(showId: Long): GetShowMetadataSyncInfo? {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext null
            database.showMetadataQueries
                .getShowMetadataSyncInfo(internalShowId)
                .executeAsOneOrNull()
        }
    }

    private companion object {
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}
