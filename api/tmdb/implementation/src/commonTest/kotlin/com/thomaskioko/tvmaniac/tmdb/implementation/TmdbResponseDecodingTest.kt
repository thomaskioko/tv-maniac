package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbSeasonDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test

internal class TmdbResponseDecodingTest {

    @Test
    fun `should decode season details given the reply has no images or credits`() = runTest {
        val dataSource = DefaultTmdbSeasonDetailsNetworkDataSource(httpClient = clientAnswering(SEASON_WITHOUT_IMAGES_OR_CREDITS))

        val response = dataSource.getSeasonDetails(id = 1399, seasonNumber = 1)

        val season = response.shouldBeInstanceOf<ApiResponse.Success<TmdbSeasonDetailsResponse>>().body
        season.episodes.size shouldBe 1
        season.images.posters.size shouldBe 0
        season.aggregateCredits.cast.size shouldBe 0
        season.aggregateCredits.crew.size shouldBe 0
    }

    @Test
    fun `should ask for aggregate credits given season details`() = runTest {
        var appended: String? = null
        val dataSource = DefaultTmdbSeasonDetailsNetworkDataSource(
            httpClient = clientAnswering(SEASON_WITHOUT_IMAGES_OR_CREDITS) { appended = it.parameters["append_to_response"] },
        )

        dataSource.getSeasonDetails(id = 1399, seasonNumber = 1)

        appended shouldBe "aggregate_credits,videos,images"
    }

    @Test
    fun `should decode season aggregate credits given an actor with two roles`() = runTest {
        val dataSource = DefaultTmdbSeasonDetailsNetworkDataSource(httpClient = clientAnswering(SEASON_WITH_AGGREGATE_CREDITS))

        val response = dataSource.getSeasonDetails(id = 93740, seasonNumber = 1)

        val season = response.shouldBeInstanceOf<ApiResponse.Success<TmdbSeasonDetailsResponse>>().body
        val actor = season.aggregateCredits.cast.single()
        actor.name shouldBe "Jared Harris"
        actor.roles.first().character shouldBe "Hari Seldon"
        actor.totalEpisodeCount shouldBe 10
    }

    @Test
    fun `should decode aggregate credits given the saved reply`() = runTest {
        var requestedPath: String? = null
        val dataSource = DefaultTmdbShowsNetworkDataSource(
            httpClient = clientAnswering(FixtureLoader.load(AGGREGATE_CREDITS_FIXTURE)) { requestedPath = it.encodedPath },
        )

        val response = dataSource.getShowAggregateCredits(tmdbId = 93740)

        requestedPath shouldBe "/3/tv/93740/aggregate_credits"
        val credits = response.shouldBeInstanceOf<ApiResponse.Success<TmdbAggregateCreditsResponse>>().body
        val actorWithTwoRoles = credits.cast.single { it.id == 2957L }
        actorWithTwoRoles.totalEpisodeCount shouldBe 11
        actorWithTwoRoles.roles.map { it.character } shouldBe listOf("Dr. Ebling Mis", "Advocate Xylas")
        credits.crew.filter { it.id == 34396L }.map { it.department } shouldBe listOf("Directing", "Production")
        credits.crew.flatMap { it.jobs }.map { it.job to it.episodeCount } shouldContain ("Co-Executive Producer" to 20)
    }

    @Test
    fun `should decode aggregate credits given the reply has no roles jobs photos or episode counts`() = runTest {
        val reply = Json.parseToJsonElement(FixtureLoader.load(AGGREGATE_CREDITS_FIXTURE))
            .without(setOf("roles", "jobs", "profile_path", "total_episode_count"))
        val dataSource = DefaultTmdbShowsNetworkDataSource(httpClient = clientAnswering(reply.toString()))

        val response = dataSource.getShowAggregateCredits(tmdbId = 93740)

        val credits = response.shouldBeInstanceOf<ApiResponse.Success<TmdbAggregateCreditsResponse>>().body
        val actor = credits.cast.first()
        actor.name shouldBe "Jared Harris"
        actor.roles shouldBe emptyList()
        actor.profilePath shouldBe null
        actor.totalEpisodeCount shouldBe null
        val member = credits.crew.first()
        member.jobs shouldBe emptyList()
        member.profilePath shouldBe null
        member.totalEpisodeCount shouldBe null
    }

    @Test
    fun `should decode show details given the next episode to air has no show id`() = runTest {
        val dataSource = DefaultTmdbShowDetailsNetworkDataSource(httpClient = clientAnswering(SHOW_WITH_NEXT_EPISODE_MISSING_SHOW_ID))

        val response = dataSource.getShowDetails(id = 1399)

        response.shouldBeInstanceOf<ApiResponse.Success<TmdbShowDetailsResponse>>().body.name shouldBe "Show"
    }

    private fun JsonElement.without(keys: Set<String>): JsonElement = when (this) {
        is JsonObject -> JsonObject((this - keys).mapValues { it.value.without(keys) })
        is JsonArray -> JsonArray(map { it.without(keys) })
        else -> this
    }

    private fun clientAnswering(body: String, onRequest: (Url) -> Unit = {}) = tmdbHttpClient(
        tmdbAccessToken = "token",
        json = Json { ignoreUnknownKeys = true },
        httpClientEngine = MockEngine { request ->
            onRequest(request.url)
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
        const val AGGREGATE_CREDITS_FIXTURE = "tmdb/credits/success.json"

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

        const val SEASON_WITH_AGGREGATE_CREDITS = """
            {
              "id": 131379,
              "name": "Season 1",
              "overview": "",
              "season_number": 1,
              "vote_average": 7.0,
              "videos": { "results": [] },
              "episodes": [],
              "aggregate_credits": {
                "cast": [
                  {
                    "id": 15440,
                    "name": "Jared Harris",
                    "total_episode_count": 10,
                    "roles": [
                      { "character": "Hari Seldon", "episode_count": 8 },
                      { "character": "Vault Hari", "episode_count": 2 }
                    ]
                  }
                ]
              }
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
