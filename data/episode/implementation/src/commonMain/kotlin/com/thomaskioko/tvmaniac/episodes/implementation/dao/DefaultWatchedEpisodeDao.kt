package com.thomaskioko.tvmaniac.episodes.implementation.dao

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.db.GetEntriesByPendingAction
import com.thomaskioko.tvmaniac.db.GetEpisodeByShowSeasonEpisodeNumber
import com.thomaskioko.tvmaniac.db.GetPreviousUnwatchedEpisodes
import com.thomaskioko.tvmaniac.db.GetWatchedEpisodes
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeDao
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncOperation
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatchParams
import com.thomaskioko.tvmaniac.episodes.api.model.MostWatchedShow
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.RecentlyWatchedEpisode
import com.thomaskioko.tvmaniac.episodes.api.model.SeasonWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.ShowWatchProgress
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedEpisodeRuntime
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedShowComposition
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultWatchedEpisodeDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dispatchers: AppCoroutineDispatchers,
    private val dateTimeProvider: DateTimeProvider,
) : WatchedEpisodeDao {

    override fun observeWatchedEpisodes(showId: Long): Flow<List<GetWatchedEpisodes>> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return flowOf(emptyList())
        return database.watchedEpisodesQueries
            .getWatchedEpisodes(internalShowId)
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .catch { emit(emptyList()) }
    }

    override fun observeRecentlyWatched(limit: Long): Flow<List<RecentlyWatchedEpisode>> {
        return database.watchedEpisodesQueries
            .getRecentlyWatched(limit)
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { rows ->
                rows.map { row ->
                    RecentlyWatchedEpisode(
                        showId = row.show_id.id,
                        showTitle = row.show_title,
                        posterPath = row.poster_path,
                        seasonNumber = row.season_number,
                        episodeNumber = row.episode_number,
                        episodeTitle = row.episode_title,
                        watchedAt = row.watched_at.takeUnless { WatchedDate.isUnknown(it) },
                    )
                }
            }
            .catch { emit(emptyList()) }
    }

    override fun observeWatchedAtWithRuntime(): Flow<List<WatchedEpisodeRuntime>> =
        database.watchedEpisodesQueries
            .watchedAtWithRuntime()
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { rows ->
                rows.map { row ->
                    WatchedEpisodeRuntime(watchedAt = row.watched_at, runtimeMinutes = row.runtime)
                }
            }
            .catch { emit(emptyList()) }

    override fun observeWatchedShowComposition(): Flow<List<WatchedShowComposition>> =
        database.watchedEpisodesQueries
            .watchedShowComposition()
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { rows ->
                rows.map { row ->
                    WatchedShowComposition(year = row.year, genres = row.genres)
                }
            }
            .catch { emit(emptyList()) }

    override suspend fun updateShowMetadata(
        tmdbId: Long,
        runtime: Long?,
        year: String?,
        genres: List<String>?,
    ) {
        withContext(dispatchers.databaseWrite) {
            database.tvShowQueries.updateWatchedShowMetadata(
                runtime = runtime,
                year = year,
                tmdbId = Id(tmdbId),
            )
            if (genres != null) {
                database.tvShowQueries.updateWatchedShowGenres(genres = genres, tmdbId = Id(tmdbId))
            }
        }
    }

    override suspend fun hasWatchedEpisodes(showId: Long): Boolean =
        withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext false
            database.watchedEpisodesQueries.hasWatchedEpisodes(internalShowId).executeAsOne()
        }

    override suspend fun countWatchedShowsMissingMetadata(): Long =
        withContext(dispatchers.databaseRead) {
            database.tvShowQueries.countWatchedShowsMissingMetadata().executeAsOne()
        }

    override suspend fun getWatchedShowsMissingGenres(): List<Long> =
        withContext(dispatchers.databaseRead) {
            database.tvShowQueries.watchedShowsMissingGenres().executeAsList().map { it.id }
        }

    override fun observeMostWatchedShows(limit: Long): Flow<List<MostWatchedShow>> =
        database.watchedEpisodesQueries
            .mostWatchedShows(limit)
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { rows ->
                rows.map { row ->
                    MostWatchedShow(
                        showId = row.show_id.id,
                        title = row.title,
                        posterPath = row.poster_path,
                        episodeCount = row.episode_count,
                        totalRuntimeMinutes = row.total_runtime ?: 0L,
                    )
                }
            }
            .catch { emit(emptyList()) }

    override suspend fun markAsWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        writeWatch(
            showId = showId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
            action = WatchedEpisodeSyncOperation.UPLOAD,
        )
    }

    override suspend fun updateWatchedDate(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        writeWatch(
            showId = showId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = includeSpecials,
            watchedAt = watchedAt,
            useReleaseDate = useReleaseDate,
            action = WatchedEpisodeSyncOperation.UPDATE,
        )
    }

    private suspend fun writeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
        watchedAt: Long?,
        useReleaseDate: Boolean,
        action: WatchedEpisodeSyncOperation,
    ) {
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val episode = getEpisodeOrNull(internalShowId, seasonNumber, episodeNumber)
                val timestamp = releaseDateOrNull(episode?.first_aired, episode?.runtime, useReleaseDate)
                    ?: watchedAt
                    ?: dateTimeProvider.nowMillis()
                val _ = database.continueWatchingQueries.upsertMembershipForLocalMark(
                    showId = internalShowId,
                    tmdbId = null,
                    watchedAt = timestamp,
                )
                val _ = database.watchedEpisodesQueries.markAsWatched(
                    show_id = internalShowId,
                    episode_id = episode?.episode_id,
                    season_number = seasonNumber,
                    episode_number = episodeNumber,
                    watched_at = timestamp,
                    pending_action = action.value,
                )
                recalculateLastWatched(internalShowId, includeSpecials)
            }
        }
    }

    override suspend fun markAsUnwatched(
        showId: Long,
        episodeId: Long,
        includeSpecials: Boolean,
    ) {
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val entry = database.watchedEpisodesQueries
                    .getEntryByShowAndEpisode(internalShowId, Id(episodeId))
                    .executeAsOneOrNull()

                if (entry != null) {
                    if (entry.trakt_id != null) {
                        val _ = database.watchedEpisodesQueries.updatePendingActionByShowAndEpisode(
                            pending_action = WatchedEpisodeSyncOperation.DELETE.value,
                            show_id = internalShowId,
                            episode_id = Id(episodeId),
                        )
                    } else {
                        val _ = database.watchedEpisodesQueries.markAsUnwatched(
                            show_id = internalShowId,
                            episode_id = Id(episodeId),
                        )
                    }
                }
                recalculateLastWatched(internalShowId, includeSpecials)
                recalculateContinueWatchingLastWatchedAt(internalShowId)
            }
        }
    }

    override fun observeSeasonWatchProgress(
        showId: Long,
        seasonNumber: Long,
    ): Flow<SeasonWatchProgress> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId)
            ?: return flowOf(SeasonWatchProgress(showId, seasonNumber, 0, 0))
        return combine(
            database.watchedEpisodesQueries
                .getWatchedEpisodesForSeason(internalShowId, seasonNumber)
                .asFlow()
                .mapToList(dispatchers.databaseRead),
            database.watchedEpisodesQueries
                .getTotalEpisodesForSeason(internalShowId, seasonNumber, nowMillis = dateTimeProvider.nowMillis())
                .asFlow()
                .map { it.executeAsOne() },
        ) { watchedEpisodes, totalCount ->
            SeasonWatchProgress(
                showId = showId,
                seasonNumber = seasonNumber,
                watchedCount = watchedEpisodes.size,
                totalCount = totalCount.toInt(),
            )
        }.catch {
            emit(SeasonWatchProgress(showId, seasonNumber, 0, 0))
        }
    }

    override fun observeShowWatchProgress(showId: Long): Flow<ShowWatchProgress> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId)
            ?: return flowOf(ShowWatchProgress(showId, 0, 0))
        return combine(
            database.watchedEpisodesQueries
                .getWatchedEpisodesCountForShow(internalShowId)
                .asFlow()
                .map { it.executeAsOne() },
            database.watchedEpisodesQueries
                .getTotalEpisodesForShow(internalShowId)
                .asFlow()
                .map { it.executeAsOne() },
        ) { watchedCount, totalCount ->
            ShowWatchProgress(
                showId = showId,
                watchedCount = watchedCount.toInt(),
                totalCount = totalCount.toInt(),
            )
        }
    }

    override fun observeAllSeasonsWatchProgress(showId: Long): Flow<List<SeasonWatchProgress>> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return flowOf(emptyList())
        return database.watchedEpisodesQueries
            .getAllSeasonsWatchProgress(internalShowId)
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { results ->
                results.map { result ->
                    SeasonWatchProgress(
                        showId = showId,
                        seasonNumber = result.season_number,
                        watchedCount = result.watched_count.toInt(),
                        totalCount = result.total_count.toInt(),
                    )
                }
            }
            .catch { emit(emptyList()) }
    }

    override suspend fun markSeasonAsWatched(
        showId: Long,
        seasonNumber: Long,
        episodes: List<EpisodeWatchParams>,
        includeSpecials: Boolean,
        watchedAt: Long?,
    ) {
        val timestamp = watchedAt ?: dateTimeProvider.nowMillis()
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val _ = database.continueWatchingQueries.upsertMembershipForLocalMark(
                    showId = internalShowId,
                    tmdbId = null,
                    watchedAt = timestamp,
                )
                episodes.forEach { episode ->
                    require(episode.seasonNumber == seasonNumber) {
                        "Episode ${episode.episodeId} - ${episode.episodeNumber} belongs to season ${episode.seasonNumber}, not $seasonNumber"
                    }
                    val episodeTimestamp = episode.watchedAt ?: timestamp
                    val _ = database.watchedEpisodesQueries.markAsWatched(
                        show_id = internalShowId,
                        episode_id = Id(episode.episodeId),
                        season_number = episode.seasonNumber,
                        episode_number = episode.episodeNumber,
                        watched_at = episodeTimestamp,
                        pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
                    )
                }
                recalculateLastWatched(internalShowId, includeSpecials)
            }
        }
    }

    override suspend fun markSeasonAsUnwatched(
        showId: Long,
        seasonNumber: Long,
        includeSpecials: Boolean,
    ) {
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val seasonRows = database.watchedEpisodesQueries
                    .getWatchedEpisodesForSeason(internalShowId, seasonNumber)
                    .executeAsList()

                seasonRows.forEach { row ->
                    if (row.trakt_id != null) {
                        val _ = database.watchedEpisodesQueries.updatePendingAction(
                            pending_action = WatchedEpisodeSyncOperation.DELETE.value,
                            id = row.watched_id,
                        )
                    } else {
                        val _ = database.watchedEpisodesQueries.deleteById(row.watched_id)
                    }
                }
                recalculateLastWatched(internalShowId, includeSpecials)
                recalculateContinueWatchingLastWatchedAt(internalShowId)
            }
        }
    }

    override suspend fun markSeasonAndPreviousAsWatched(
        showId: Long,
        seasonNumber: Long,
        includeSpecials: Boolean,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val timestamp = watchedAt ?: dateTimeProvider.nowMillis()
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val unwatchedEpisodesInPreviousSeasons = database.watchedEpisodesQueries
                    .getUnwatchedEpisodesInPreviousSeasons(
                        showId = internalShowId,
                        season_number = seasonNumber,
                        include_specials = if (includeSpecials) 1L else 0L,
                        nowMillis = dateTimeProvider.nowMillis(),
                    )
                    .executeAsList()

                unwatchedEpisodesInPreviousSeasons.forEach { episode ->
                    val _ = database.watchedEpisodesQueries.markAsWatched(
                        show_id = internalShowId,
                        episode_id = episode.episode_id,
                        season_number = episode.season_number,
                        episode_number = episode.episode_number,
                        watched_at = releaseDateOrNull(episode.first_aired, episode.runtime, useReleaseDate) ?: timestamp,
                        pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
                    )
                }

                val currentSeasonEpisodes = database.watchedEpisodesQueries
                    .getUnwatchedEpisodesForSeason(internalShowId, seasonNumber, nowMillis = dateTimeProvider.nowMillis())
                    .executeAsList()

                val _ = database.continueWatchingQueries.upsertMembershipForLocalMark(
                    showId = internalShowId,
                    tmdbId = null,
                    watchedAt = timestamp,
                )

                currentSeasonEpisodes.forEach { episode ->
                    val _ = database.watchedEpisodesQueries.markAsWatched(
                        show_id = internalShowId,
                        episode_id = episode.episode_id,
                        season_number = episode.season_number,
                        episode_number = episode.episode_number,
                        watched_at = releaseDateOrNull(episode.first_aired, episode.runtime, useReleaseDate) ?: timestamp,
                        pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
                    )
                }

                recalculateLastWatched(internalShowId, includeSpecials)
            }
        }
    }

    override suspend fun markEpisodeAndPreviousAsWatched(
        showId: Long,
        episodeId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ) {
        val timestamp = watchedAt ?: dateTimeProvider.nowMillis()
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                val unwatchedEpisodes = getPreviousUnwatchedEpisodes(
                    showId = internalShowId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    includeSpecials = includeSpecials,
                )

                unwatchedEpisodes.forEach { episode ->
                    val _ = database.watchedEpisodesQueries.markAsWatched(
                        show_id = internalShowId,
                        episode_id = episode.episode_id,
                        season_number = episode.season_number,
                        episode_number = episode.episode_number,
                        watched_at = releaseDateOrNull(episode.first_aired, episode.runtime, useReleaseDate) ?: timestamp,
                        pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
                    )
                }

                val markedEpisode = getEpisodeOrNull(internalShowId, seasonNumber, episodeNumber)
                val _ = database.continueWatchingQueries.upsertMembershipForLocalMark(
                    showId = internalShowId,
                    tmdbId = null,
                    watchedAt = timestamp,
                )
                val _ = database.watchedEpisodesQueries.markAsWatched(
                    show_id = internalShowId,
                    episode_id = Id(episodeId),
                    season_number = seasonNumber,
                    episode_number = episodeNumber,
                    watched_at = releaseDateOrNull(markedEpisode?.first_aired, markedEpisode?.runtime, useReleaseDate)
                        ?: timestamp,
                    pending_action = WatchedEpisodeSyncOperation.UPLOAD.value,
                )
                recalculateLastWatched(internalShowId, includeSpecials)
            }
        }
    }

    private fun getPreviousUnwatchedEpisodes(
        showId: Id<ShowId>,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
    ): List<GetPreviousUnwatchedEpisodes> {
        val unwatchedEpisodes = database.watchedEpisodesQueries
            .getPreviousUnwatchedEpisodes(
                showId = showId,
                season_number = seasonNumber,
                episode_number = episodeNumber,
                include_specials = if (includeSpecials) 1L else 0L,
                nowMillis = dateTimeProvider.nowMillis(),
            )
            .executeAsList()
        return unwatchedEpisodes
    }

    private fun getEpisodeOrNull(
        showId: Id<ShowId>,
        seasonNumber: Long,
        episodeNumber: Long,
    ): GetEpisodeByShowSeasonEpisodeNumber? {
        return database.episodesQueries
            .getEpisodeByShowSeasonEpisodeNumber(
                showId = showId,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
            )
            .executeAsOneOrNull()
    }

    private fun releaseDateOrNull(firstAired: Long?, runtimeMinutes: Long?, useReleaseDate: Boolean): Long? =
        if (useReleaseDate) WatchedDate.releaseDateMillis(firstAired, runtimeMinutes) else null

    private fun recalculateLastWatched(showId: Id<ShowId>, includeSpecials: Boolean) {
        database.showMetadataQueries.recalculateLastWatched(
            showId = showId,
            include_specials = if (includeSpecials) 1L else 0L,
            unknown_millis = WatchedDate.UNKNOWN_MILLIS,
        )
    }

    private fun recalculateContinueWatchingLastWatchedAt(showId: Id<ShowId>) {
        val maxWatchedAt = database.watchedEpisodesQueries
            .getMaxWatchedAtForShow(showId)
            .executeAsOne()
            .last_watched_at
            ?: return
        database.continueWatchingQueries.updateLastWatchedAt(
            lastWatchedAt = maxWatchedAt,
            showId = showId,
        )
    }

    override suspend fun getUnwatchedEpisodesForSeason(
        showId: Long,
        seasonNumber: Long,
        watchedAt: Long?,
        useReleaseDate: Boolean,
    ): List<EpisodeWatchParams> {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext emptyList()
            database.watchedEpisodesQueries
                .getUnwatchedEpisodesForSeason(internalShowId, seasonNumber, nowMillis = dateTimeProvider.nowMillis())
                .executeAsList()
                .map { result ->
                    EpisodeWatchParams(
                        episodeId = result.episode_id.id,
                        seasonNumber = result.season_number,
                        episodeNumber = result.episode_number,
                        watchedAt = releaseDateOrNull(result.first_aired, result.runtime, useReleaseDate) ?: watchedAt,
                    )
                }
        }
    }

    override suspend fun getUnwatchedEpisodeCountUpToEpisode(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
        includeSpecials: Boolean,
    ): Long {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext 0L
            val previous = getPreviousUnwatchedEpisodes(internalShowId, seasonNumber, episodeNumber, includeSpecials)
            val isEpisodeUnwatched = database.watchedEpisodesQueries
                .getUnwatchedEpisodesForSeason(internalShowId, seasonNumber, nowMillis = dateTimeProvider.nowMillis())
                .executeAsList()
                .any { it.episode_number == episodeNumber }
            previous.size + if (isEpisodeUnwatched) 1L else 0L
        }
    }

    override suspend fun getPreviousEpisodeWatch(
        showId: Long,
        seasonNumber: Long,
        episodeNumber: Long,
    ): PreviousEpisodeWatch? {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext null
            database.watchedEpisodesQueries
                .previousEpisodeWatch(showId = internalShowId, season_number = seasonNumber, episode_number = episodeNumber)
                .executeAsOneOrNull()
                ?.takeUnless { WatchedDate.isUnknown(it.watched_at) }
                ?.let { row ->
                    PreviousEpisodeWatch(
                        seasonNumber = row.season_number,
                        episodeNumber = row.episode_number,
                        watchedAt = row.watched_at,
                    )
                }
        }
    }

    override suspend fun getUnwatchedEpisodeCountInPreviousSeasons(
        showId: Long,
        seasonNumber: Long,
        includeSpecials: Boolean,
    ): Long {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext 0L
            database.watchedEpisodesQueries
                .getUnwatchedEpisodeCountInPreviousSeasons(
                    showId = internalShowId,
                    season_number = seasonNumber,
                    include_specials = if (includeSpecials) 1L else 0L,
                    nowMillis = dateTimeProvider.nowMillis(),
                )
                .executeAsOne()
        }
    }

    override fun observeUnwatchedCountInPreviousSeasons(
        showId: Long,
        seasonNumber: Long,
        includeSpecials: Boolean,
    ): Flow<Long> {
        val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return flowOf(0L)
        return database.watchedEpisodesQueries
            .getUnwatchedEpisodeCountInPreviousSeasons(
                showId = internalShowId,
                season_number = seasonNumber,
                include_specials = if (includeSpecials) 1L else 0L,
                nowMillis = dateTimeProvider.nowMillis(),
            )
            .asFlow()
            .map { it.executeAsOne() }
            .catch { emit(0L) }
    }

    override suspend fun entriesByPendingAction(action: WatchedEpisodeSyncOperation): List<GetEntriesByPendingAction> {
        return withContext(dispatchers.databaseRead) {
            database.watchedEpisodesQueries
                .getEntriesByPendingAction(action.value)
                .executeAsList()
        }
    }

    override suspend fun updatePendingAction(id: Long, action: WatchedEpisodeSyncOperation) {
        withContext(dispatchers.databaseWrite) {
            database.watchedEpisodesQueries.updatePendingAction(action.value, id)
        }
    }

    override suspend fun updatePendingActions(ids: List<Long>, action: WatchedEpisodeSyncOperation) {
        if (ids.isEmpty()) return
        withContext(dispatchers.databaseWrite) {
            database.transaction {
                ids.forEach { id ->
                    val _ = database.watchedEpisodesQueries.updatePendingAction(action.value, id)
                }
            }
        }
    }

    override fun deleteAll() {
        database.watchedEpisodesQueries.deleteAll()
    }

    override suspend fun countPendingActions(): Long {
        return withContext(dispatchers.databaseRead) {
            database.watchedEpisodesQueries.countPendingActions().executeAsOne()
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(dispatchers.databaseWrite) {
            database.watchedEpisodesQueries.deleteById(id)
        }
    }

    override suspend fun deleteByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        withContext(dispatchers.databaseWrite) {
            database.transaction {
                ids.forEach { id ->
                    val _ = database.watchedEpisodesQueries.deleteById(id)
                }
            }
        }
    }

    override suspend fun upsertBatchFromTrakt(
        showId: Long,
        entries: List<WatchedEpisodeEntry>,
        includeSpecials: Boolean,
    ) {
        if (entries.isEmpty()) return

        val syncedAt = dateTimeProvider.nowMillis()

        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.transaction {
                entries.forEach { entry ->
                    val _ = database.watchedEpisodesQueries.upsertFromTrakt(
                        show_id = internalShowId,
                        episode_id = entry.episodeId?.let { Id(it) },
                        season_number = entry.seasonNumber,
                        episode_number = entry.episodeNumber,
                        watched_at = entry.watchedAt.toEpochMilliseconds(),
                        trakt_id = entry.traktId,
                        synced_at = syncedAt,
                        pending_action = WatchedEpisodeSyncOperation.NOTHING.value,
                    )
                }

                database.watchedEpisodesQueries.deleteStaleWatchedEpisodes(
                    showId = internalShowId,
                    syncedAt = syncedAt,
                )

                recalculateLastWatched(internalShowId, includeSpecials)
            }
        }
    }

    override suspend fun getShowSyncRemoteUpdatedAt(showId: Long, provider: String): Long? {
        return withContext(dispatchers.databaseRead) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext null
            database.watchedShowSyncLogQueries
                .getRemoteUpdatedAt(internalShowId, provider)
                .executeAsOneOrNull()
        }
    }

    override suspend fun upsertShowSyncLog(showId: Long, provider: String, remoteUpdatedAt: Long) {
        withContext(dispatchers.databaseWrite) {
            val internalShowId = showIdResolver.showIdForTmdbId(showId) ?: return@withContext
            database.watchedShowSyncLogQueries.upsert(
                show_id = internalShowId,
                provider = provider,
                remote_updated_at = remoteUpdatedAt,
            )
        }
    }

    override suspend fun deleteAllShowSyncLogs() {
        withContext(dispatchers.databaseWrite) {
            database.watchedShowSyncLogQueries.deleteAll()
        }
    }
}
