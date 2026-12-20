package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbSeasonDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test

internal class TmdbResponseDecodingTest {

    @Test
    fun `should decode season details given the reply has no images or credits`() = runTest {
        val dataSource = DefaultTmdbSeasonDetailsNetworkDataSource(httpClient = clientAnswering(SEASON_WITHOUT_IMAGES_OR_CREDITS))

        val response = dataSource.getSeasonDetails(id = 1399, seasonNumber = 1)

        val season = response.shouldBeInstanceOf<ApiResponse.Success<TmdbSeasonDetailsResponse>>().body
        season.episodes.size shouldBe 1
        season.images.posters.size shouldBe 0
        season.credits.cast.size shouldBe 0
    }

    @Test
    fun `should decode show details given the next episode to air has no show id`() = runTest {
        val dataSource = DefaultTmdbShowDetailsNetworkDataSource(httpClient = clientAnswering(SHOW_WITH_NEXT_EPISODE_MISSING_SHOW_ID))

        val response = dataSource.getShowDetails(id = 1399)

        response.shouldBeInstanceOf<ApiResponse.Success<TmdbShowDetailsResponse>>().body.name shouldBe "Show"
    }

    private fun clientAnswering(body: String) = tmdbHttpClient(
        tmdbAccessToken = "token",
        json = Json { ignoreUnknownKeys = true },
        httpClientEngine = MockEngine {
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        },
        kermitLogger = FakeLogger(),
        internetConnectionChecker = FakeInternetConnectionChecker(),
    )

    private companion object {
        const val SEASON_WITHOUT_IMAGES_OR_CREDITS = """
            {
              "id": 3624,
              "name": "Season 1",
              "overview": "",
              "season_number": 1,
              "vote_average": 8.3,
              "videos": { "results": [] },
              "episodes": [
                {
                  "id": 63056,
                  "episode_number": 1,
                  "name": "Pilot",
                  "overview": "",
                  "season_number": 1,
                  "show_id": 1399,
                  "vote_average": 8.0,
                  "vote_count": 10
                }
              ]
            }
        """

        const val SHOW_WITH_NEXT_EPISODE_MISSING_SHOW_ID = """
            {
              "adult": false,
              "genres": [],
              "id": 1399,
              "name": "Show",
              "next_episode_to_air": {
                "id": 1,
                "name": "Next",
                "overview": "",
                "vote_average": 0.0,
                "vote_count": 0,
                "air_date": "2027-01-01",
                "episode_number": 2,
                "episode_type": "standard",
                "season_number": 1
              },
              "networks": [],
              "number_of_episodes": 2,
              "number_of_seasons": 1,
              "overview": "",
              "popularity": 1.0,
              "seasons": [],
              "status": "Returning Series",
              "vote_average": 8.0,
              "vote_count": 10,
              "videos": { "results": [] },
              "credits": {}
            }
        """
    }
}
