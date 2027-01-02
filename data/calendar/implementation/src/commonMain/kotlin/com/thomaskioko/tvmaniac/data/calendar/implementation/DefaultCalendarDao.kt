package com.thomaskioko.tvmaniac.data.calendar.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.calendar.CalendarDao
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.db.ObserveEntriesBetweenDates
import com.thomaskioko.tvmaniac.db.ShowIdResolver
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultCalendarDao(
    private val database: TvManiacDatabase,
    private val showIdResolver: ShowIdResolver,
    private val dateTimeProvider: DateTimeProvider,
    private val dispatchers: AppCoroutineDispatchers,
) : CalendarDao {

    override fun observeEntriesBetweenDates(startDate: Long, endDate: Long): Flow<List<CalendarEntry>> =
        database.calendarQueries
            .observeEntriesBetweenDates(startDate, endDate)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { entries ->
                val nowMillis = dateTimeProvider.nowMillis()
                entries.map { it.toCalendarEntry(nowMillis) }
            }

    override fun upsert(entry: CalendarEntry) {
        val internalShowId = showIdResolver.showIdForTraktId(entry.showId) ?: return
        database.calendarQueries.upsert(
            show_id = internalShowId,
            trakt_id = entry.episodeId,
            season_number = entry.seasonNumber.toLong(),
            episode_number = entry.episodeNumber.toLong(),
            episode_title = entry.episodeTitle,
            air_date = entry.airDate,
            show_title = entry.showTitle,
            show_poster_path = entry.showPosterPath,
            network = entry.network,
            runtime = entry.runtime?.toLong(),
            overview = entry.overview,
            rating = entry.rating,
            votes = entry.votes?.toLong(),
            has_air_time = entry.hasAirTime,
        )
    }

    override fun upsertFromRemote(entry: RemoteCalendarEntry, posterPath: String?) {
        val internalShowId = showIdResolver.showIdForTmdbId(entry.tmdbId) ?: return
        val airDate = entry.dayWithoutAirTime?.atStartOfDayIn(dateTimeProvider.getTimeZone())
            ?: Instant.parse(entry.firstAiredIso)
        database.calendarQueries.upsert(
            show_id = internalShowId,
            trakt_id = entry.episodeTraktId,
            season_number = entry.seasonNumber.toLong(),
            episode_number = entry.episodeNumber.toLong(),
            episode_title = entry.episodeTitle,
            air_date = airDate.toEpochMilliseconds(),
            show_title = entry.showTitle,
            show_poster_path = posterPath,
            network = null,
            runtime = entry.runtime?.toLong(),
            overview = entry.overview,
            rating = entry.rating,
            votes = entry.votes?.toLong(),
            has_air_time = entry.dayWithoutAirTime == null,
        )
    }

    override fun deleteEntriesInRange(startDate: Long, endDate: Long) {
        database.calendarQueries.deleteEntriesInRange(startDate, endDate)
    }

    override fun deleteOldEntries(cutoffDate: Long) {
        database.calendarQueries.deleteOldEntries(cutoffDate)
    }

    override fun deleteAll() {
        database.calendarQueries.deleteAll()
    }
}

private fun ObserveEntriesBetweenDates.toCalendarEntry(nowMillis: Long): CalendarEntry {
    val firstAired = if (episode_id == null) air_date else first_aired
    return CalendarEntry(
        showId = show_id.id,
        episodeId = episode_id?.id,
        seasonId = season_id?.id,
        seasonNumber = season_number.toInt(),
        episodeNumber = episode_number.toInt(),
        episodeTitle = episode_title,
        airDate = air_date,
        hasAirTime = has_air_time,
        showTitle = show_title,
        showPosterPath = show_poster_path,
        network = network,
        runtime = runtime?.toInt(),
        overview = overview,
        rating = rating,
        votes = votes?.toInt(),
        isWatched = is_watched,
        hasAired = firstAired == null || firstAired <= nowMillis,
        isShowFollowed = is_show_followed == 1L,
    )
}
