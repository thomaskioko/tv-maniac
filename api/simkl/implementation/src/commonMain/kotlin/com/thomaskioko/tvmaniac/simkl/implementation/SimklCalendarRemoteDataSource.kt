package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.SimklDataApi
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.safeRequest
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.map
import com.thomaskioko.tvmaniac.data.calendar.CalendarRemoteDataSource
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.simkl.api.model.SimklCalendarEntry
import com.thomaskioko.tvmaniac.simkl.api.model.SimklCalendarResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import io.ktor.http.path
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class SimklCalendarRemoteDataSource(
    @SimklDataApi private val httpClient: HttpClient,
    private val followedShowsDao: FollowedShowsDao,
) : CalendarRemoteDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.SIMKL

    override suspend fun getCalendarEntries(
        startDate: String,
        days: Int,
    ): ApiResponse<List<RemoteCalendarEntry>> {
        val trackedTmdbIds = followedShowsDao.entries()
            .mapNotNull { it.tmdbId }
            .toSet()

        if (trackedTmdbIds.isEmpty()) return ApiResponse.Success(emptyList())

        return fetchCalendarFeed("calendar/v2/tv.json").map { response ->
            response.calendar.mapNotNull { entry ->
                val show = response.metadata[entry.simklId.toString()]
                val tmdbId = show?.ids?.tmdb?.toLongOrNull()?.takeIf { it in trackedTmdbIds } ?: return@mapNotNull null
                entry.toRemoteCalendarEntry(tmdbId = tmdbId, showTitle = show.title ?: "")
            }
        }
    }

    private suspend fun fetchCalendarFeed(path: String): ApiResponse<SimklCalendarResponse> =
        httpClient.safeRequest {
            url { path(path) }
            method = HttpMethod.Get
        }
}

private val homeTimeZone = TimeZone.of("America/New_York")

private fun SimklCalendarEntry.toRemoteCalendarEntry(tmdbId: Long, showTitle: String): RemoteCalendarEntry? {
    val episodeNumber = episode?.episode ?: return null
    return RemoteCalendarEntry(
        tmdbId = tmdbId,
        episodeTraktId = null,
        showTitle = showTitle,
        episodeTitle = null,
        seasonNumber = episode?.season ?: 1,
        episodeNumber = episodeNumber,
        firstAiredIso = date,
        runtime = null,
        overview = null,
        rating = null,
        votes = null,
        dayWithoutAirTime = if (hasTime) null else Instant.parse(date).toLocalDateTime(homeTimeZone).date,
    )
}
