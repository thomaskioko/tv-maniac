package com.thomaskioko.tvmaniac.data.calendar.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.storeBuilder
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.usingDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.calendar.CalendarDao
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.CalendarRemoteDataSource
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig.CALENDAR_SHOWS
import com.thomaskioko.tvmaniac.shows.api.TvShowsDao
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import kotlin.time.Instant

public data class CalendarParams(
    val startEpoch: Long,
    val endEpoch: Long,
    val syncedShowIds: Set<Long>,
) {
    private val firstUtcDay: Long = startEpoch.floorDiv(DAY_MILLIS)
    private val lastUtcDay: Long = (endEpoch - 1).floorDiv(DAY_MILLIS)

    val startDate: String = Instant.fromEpochMilliseconds(firstUtcDay * DAY_MILLIS).toString().substringBefore('T')
    val days: Int = (lastUtcDay - firstUtcDay + 1).toInt()
    val syncedShowsRequestId: Long = syncedShowIds.sorted().fold(1L) { id, showId -> id * HASH_MULTIPLIER + showId }
    val requestId: Long = listOf(startEpoch, endEpoch).fold(syncedShowsRequestId) { id, epoch -> id * HASH_MULTIPLIER + epoch }

    private companion object {
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
        private const val HASH_MULTIPLIER = 1_000_003L
    }
}

@Inject
@SingleIn(AppScope::class)
public class CalendarStore(
    private val activeSource: () -> CalendarRemoteDataSource?,
    private val calendarDao: CalendarDao,
    private val tvShowsDao: TvShowsDao,
    private val followedShowsDao: FollowedShowsDao,
    private val requestManagerRepository: RequestManagerRepository,
    private val databaseTransactionRunner: DatabaseTransactionRunner,
    private val dispatchers: AppCoroutineDispatchers,
) : Store<CalendarParams, List<CalendarEntry>> by storeBuilder(
    fetcher = Fetcher.of { params: CalendarParams ->
        val source = activeSource() ?: throw AuthenticationException("No active calendar provider")
        source.getCalendarEntries(params.startDate, params.days).getOrThrow()
    },
    sourceOfTruth = SourceOfTruth.of(
        reader = { params: CalendarParams ->
            calendarDao.observeEntriesBetweenDates(params.startEpoch, params.endEpoch)
        },
        writer = { params: CalendarParams, response: List<RemoteCalendarEntry> ->
            withContext(dispatchers.databaseWrite) {
                databaseTransactionRunner {
                    if (followedShowsDao.syncedTmdbIds() != params.syncedShowIds) return@databaseTransactionRunner

                    calendarDao.deleteEntriesInRange(params.startEpoch, params.endEpoch)

                    val tmdbIds = response.map { it.tmdbId }.distinct()
                    val postersByTmdbId = tvShowsDao.getShowsByIds(tmdbIds)
                        .associate { it.tmdbId to it.posterPath }

                    response.forEach { entry ->
                        calendarDao.upsertFromRemote(
                            entry = entry,
                            posterPath = postersByTmdbId[entry.tmdbId],
                        )
                    }

                    val isNewSetOfShows = requestManagerRepository.isRequestExpired(
                        entityId = params.syncedShowsRequestId,
                        requestType = CALENDAR_SHOWS.name,
                        threshold = CALENDAR_SHOWS.duration,
                    )
                    if (isNewSetOfShows) {
                        requestManagerRepository.deleteByType(CALENDAR_SHOWS.name)
                        requestManagerRepository.upsert(
                            entityId = params.syncedShowsRequestId,
                            requestType = CALENDAR_SHOWS.name,
                        )
                    }
                    requestManagerRepository.upsert(
                        entityId = params.requestId,
                        requestType = CALENDAR_SHOWS.name,
                    )
                }
            }
        },
    ).usingDispatchers(
        readDispatcher = dispatchers.databaseRead,
        writeDispatcher = dispatchers.databaseWrite,
    ),
).build()
