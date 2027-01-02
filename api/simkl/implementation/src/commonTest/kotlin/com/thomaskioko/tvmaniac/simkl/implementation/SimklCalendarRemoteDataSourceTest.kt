package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.time.Instant

internal class SimklCalendarRemoteDataSourceTest {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private fun buildSource(
        engine: MockEngine,
        followedEntries: List<FollowedShowEntry> = emptyList(),
    ): SimklCalendarRemoteDataSource {
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(json = json) }
        }
        val dao = FakeFollowedShowsDao()
        dao.setEntries(followedEntries)
        return SimklCalendarRemoteDataSource(
            httpClient = client,
            followedShowsDao = dao,
        )
    }

    @Test
    fun `should report simkl as its provider`() {
        val source = buildSource(
            engine = MockEngine { respond(EMPTY_FEED, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) },
        )
        source.provider shouldBe SyncProviderSource.SIMKL
    }

    @Test
    fun `should return empty list given no shows are tracked`() = runTest {
        val engine = MockEngine { respond(EMPTY_FEED, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }

        val source = buildSource(engine = engine, followedEntries = emptyList())

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        success.body.shouldBeEmpty()
    }

    @Test
    fun `should filter entries to only tracked shows given mixed tmdb ids in feed`() = runTest {
        val trackedTmdbId = 1396L

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            val body = when {
                path == "/calendar/v2/tv.json" -> TV_FEED_WITH_TWO_SHOWS
                else -> EMPTY_FEED
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val source = buildSource(
            engine = engine,
            followedEntries = listOf(
                followedEntry(tmdbId = trackedTmdbId),
            ),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        success.body.map { it.tmdbId } shouldBe listOf(trackedTmdbId)
    }

    @Test
    fun `should map calendar entry fields correctly given valid feed entry`() = runTest {
        val trackedTmdbId = 1396L

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            val body = when {
                path == "/calendar/v2/tv.json" -> TV_FEED_SINGLE_SHOW
                else -> EMPTY_FEED
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val source = buildSource(
            engine = engine,
            followedEntries = listOf(followedEntry(tmdbId = trackedTmdbId)),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        val entry = success.body.single()
        entry.tmdbId shouldBe trackedTmdbId
        entry.showTitle shouldBe "Breaking Bad"
        entry.episodeTitle.shouldBeNull()
        entry.seasonNumber shouldBe 1
        entry.episodeNumber shouldBe 1
        entry.firstAiredIso shouldBe "2026-04-19T03:00:00Z"
        entry.runtime.shouldBeNull()
    }

    @Test
    fun `should default season to 1 given entry without a season`() = runTest {
        val trackedTmdbId = 1396L

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            val body = when {
                path == "/calendar/v2/tv.json" -> TV_FEED_NO_SEASON
                else -> EMPTY_FEED
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val source = buildSource(
            engine = engine,
            followedEntries = listOf(followedEntry(tmdbId = trackedTmdbId)),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        success.body.single().seasonNumber shouldBe 1
    }

    @Test
    fun `should give the New York day given only the day is known`() = runTest {
        val feed = """
            {
              "calendar": [
                { "simkl_id": 1, "date": "2026-12-22T05:00:00Z", "has_time": false, "episode": { "season": 1, "episode": 1 } },
                { "simkl_id": 1, "date": "2026-07-13T04:00:00Z", "has_time": false, "episode": { "season": 1, "episode": 2 } },
                { "simkl_id": 1, "date": "2026-12-22T05:00:00Z", "has_time": true, "episode": { "season": 1, "episode": 3 } },
                { "simkl_id": 1, "date": "2026-12-22T05:00:00Z", "episode": { "season": 1, "episode": 4 } }
              ],
              "metadata": { "1": { "title": "Breaking Bad", "ids": { "tmdb": "1396" } } }
            }
        """.trimIndent()
        val source = buildSource(
            engine = MockEngine { respond(feed, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) },
            followedEntries = listOf(followedEntry(tmdbId = 1396L)),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        success.body.map { it.dayWithoutAirTime } shouldBe listOf(LocalDate(2026, 12, 22), LocalDate(2026, 7, 13), null, null)
    }

    @Test
    fun `should propagate error given feed fails`() = runTest {
        val trackedTmdbId = 1396L
        val engine = MockEngine { respond("Internal Server Error", HttpStatusCode.InternalServerError, headersOf()) }

        val source = buildSource(
            engine = engine,
            followedEntries = listOf(followedEntry(tmdbId = trackedTmdbId)),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        result.shouldBeInstanceOf<ApiResponse.Error<*>>()
    }

    @Test
    fun `should skip only the entries given their show has no tmdb id or no metadata`() = runTest {
        val trackedTmdbId = 1396L

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            val body = when {
                path == "/calendar/v2/tv.json" -> TV_FEED_WITH_MISSING_IDS
                else -> EMPTY_FEED
            }
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val source = buildSource(
            engine = engine,
            followedEntries = listOf(followedEntry(tmdbId = trackedTmdbId)),
        )

        val result = source.getCalendarEntries(startDate = "2026-04-19", days = 7)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<List<RemoteCalendarEntry>>>()
        success.body.map { it.tmdbId } shouldBe listOf(trackedTmdbId)
    }
}

private fun followedEntry(tmdbId: Long): FollowedShowEntry = FollowedShowEntry(
    showId = tmdbId,
    tmdbId = tmdbId,
    followedAt = Instant.fromEpochSeconds(0),
)

private const val EMPTY_FEED = """{"calendar":[],"metadata":{}}"""

private val TV_FEED_SINGLE_SHOW = """
{
  "calendar": [
    {
      "simkl_id": 583436,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "finale_type": null,
      "episode": {
        "season": 1,
        "episode": 1,
        "title": "Pilot",
        "runtime": 58,
        "url": "https://simkl.com/tv/583436/breaking-bad/season-1/episode-1/"
      }
    }
  ],
  "metadata": {
    "583436": {
      "title": "Breaking Bad",
      "ids": {
        "simkl_id": 583436,
        "slug": "breaking-bad",
        "tmdb": "1396",
        "imdb": "tt0903747"
      }
    }
  }
}
""".trimIndent()

private val TV_FEED_WITH_TWO_SHOWS = """
{
  "calendar": [
    {
      "simkl_id": 583436,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "episode": { "season": 1, "episode": 1 }
    },
    {
      "simkl_id": 1399,
      "date": "2026-04-26T03:00:00Z",
      "has_time": true,
      "episode": { "season": 1, "episode": 1 }
    }
  ],
  "metadata": {
    "583436": {
      "title": "Breaking Bad",
      "ids": { "simkl_id": 583436, "tmdb": "1396" }
    },
    "1399": {
      "title": "Game of Thrones",
      "ids": { "simkl_id": 1399, "tmdb": "1399" }
    }
  }
}
""".trimIndent()

private val TV_FEED_NO_SEASON = """
{
  "calendar": [
    {
      "simkl_id": 583436,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "episode": { "episode": 1 }
    }
  ],
  "metadata": {
    "583436": {
      "title": "Breaking Bad",
      "ids": { "simkl_id": 583436, "tmdb": "1396" }
    }
  }
}
""".trimIndent()

private val TV_FEED_WITH_MISSING_IDS = """
{
  "calendar": [
    {
      "simkl_id": 1,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "episode": { "season": 1, "episode": 1 }
    },
    {
      "simkl_id": 2,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "episode": { "season": 1, "episode": 1 }
    },
    {
      "simkl_id": 583436,
      "date": "2026-04-19T03:00:00Z",
      "has_time": true,
      "episode": { "season": 1, "episode": 1 }
    }
  ],
  "metadata": {
    "583436": {
      "title": "Breaking Bad",
      "ids": { "simkl_id": 583436, "tmdb": "1396" }
    },
    "1": {
      "title": "No TMDB Id Show",
      "ids": { "simkl_id": 1, "slug": "no-tmdb-id-show" }
    }
  }
}
""".trimIndent()
