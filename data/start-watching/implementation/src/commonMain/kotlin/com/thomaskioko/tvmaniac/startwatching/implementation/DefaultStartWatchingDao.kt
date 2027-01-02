package com.thomaskioko.tvmaniac.startwatching.implementation

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.db.StartWatchingShows
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingDao
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultStartWatchingDao(
    private val database: TvManiacDatabase,
    private val dispatchers: AppCoroutineDispatchers,
    private val dateTimeProvider: DateTimeProvider,
) : StartWatchingDao {

    override fun observeStartWatchingShows(): Flow<List<StartWatchingShow>> =
        startWatchingShowsQuery()
            .asFlow()
            .mapToList(dispatchers.databaseRead)
            .map { rows -> rows.map { it.toStartWatchingShow() } }
            .catch { emit(emptyList()) }

    override suspend fun getStartWatchingShows(): List<StartWatchingShow> =
        withContext(dispatchers.databaseRead) {
            startWatchingShowsQuery().executeAsList().map { it.toStartWatchingShow() }
        }

    private fun startWatchingShowsQuery(): Query<StartWatchingShows> =
        database.startWatchingQueries.startWatchingShows(
            nowMillis = dateTimeProvider.nowMillis(),
            currentYear = dateTimeProvider.currentYear().toLong(),
        )
}

private fun StartWatchingShows.toStartWatchingShow(): StartWatchingShow =
    StartWatchingShow(
        showId = show_id.id,
        tmdbId = tmdb_id.id,
        title = title,
        posterPath = poster_path,
        year = year,
        inLibrary = in_library == 1L,
        voteAverage = ratings,
        episodeId = episode_id?.id,
        episodeTitle = episode_name,
        seasonId = season_id?.id,
        seasonNumber = season_number,
        episodeNumber = episode_number,
        runtime = runtime,
        episodeStillPath = still_path,
        episodeOverview = episode_overview,
        firstAired = first_aired,
    )
