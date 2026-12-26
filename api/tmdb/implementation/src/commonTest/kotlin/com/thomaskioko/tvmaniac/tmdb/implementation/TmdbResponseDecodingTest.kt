package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbAggregateCreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbSeasonDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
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
import kotlinx.serialization.json.JsonNull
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

    @Test
    fun `should ask for the person with the tv credits given a person id`() = runTest {
        var requested: Url? = null
        val dataSource = DefaultTmdbPersonNetworkDataSource(
            httpClient = clientAnswering(FixtureLoader.load(PERSON_FIXTURE)) { requested = it },
        )

        dataSource.getPerson(id = 15440)

        requested?.encodedPath shouldBe "/3/person/15440"
        requested?.parameters?.get("append_to_response") shouldBe "tv_credits"
    }

    @Test
    fun `should decode the person given the saved reply`() = runTest {
        val person = decodePerson(FixtureLoader.load(PERSON_FIXTURE))

        person.id shouldBe 15440L
        person.name shouldBe "Jared Harris"
        person.biography.orEmpty() shouldStartWith "Jared Francis Harris (born Aug"
        person.birthday shouldBe "1961-08-24"
        person.deathday shouldBe null
        person.placeOfBirth shouldBe "London, England, UK"
        person.profilePath shouldBe "/r9nIq0jPz1oBm4WwtlZhqlsX8p0.jpg"
        person.knownForDepartment shouldBe "Acting"
        val foundation = person.tvCredits?.cast.orEmpty().single { it.id == 93740L }
        foundation.name shouldBe "Foundation"
        foundation.posterPath shouldBe "/tg9I5pOY4M9CKj8U0cxVBTsm5eh.jpg"
        foundation.firstAirDate shouldBe "2021-09-23"
        foundation.character shouldBe "Hari Seldon"
        foundation.episodeCount shouldBe 30
        person.tvCredits?.cast.orEmpty().single { it.id == 4040L }.posterPath shouldBe null
        val directed = person.tvCredits?.crew.orEmpty().single()
        directed.id shouldBe 1104L
        directed.job shouldBe "Director"
        directed.episodeCount shouldBe 1
    }

    @Test
    fun `should decode the person given the reply has no biography birthday place of birth or tv credits`() = runTest {
        val reply = Json.parseToJsonElement(FixtureLoader.load(PERSON_FIXTURE))
            .without(setOf("biography", "birthday", "place_of_birth", "tv_credits"))

        val person = decodePerson(reply.toString())

        person.name shouldBe "Jared Harris"
        person.biography shouldBe null
        person.birthday shouldBe null
        person.placeOfBirth shouldBe null
        person.tvCredits shouldBe null
    }

    @Test
    fun `should decode the person given every value of the reply is null`() = runTest {
        val reply = Json.parseToJsonElement(FixtureLoader.load(PERSON_FIXTURE)).withNullValues()

        val person = decodePerson(reply.toString())

        person.id shouldBe null
        person.name shouldBe null
        val credit = person.tvCredits?.cast.orEmpty().first()
        credit.id shouldBe null
        credit.name shouldBe null
        credit.episodeCount shouldBe null
    }

    @Test
    fun `should decode the person given the lists of the tv credits are null`() = runTest {
        val person = decodePerson("""{ "id": 15440, "tv_credits": { "cast": null, "crew": null } }""")

        person.tvCredits?.cast shouldBe null
        person.tvCredits?.crew shouldBe null
    }

    private suspend fun decodePerson(reply: String): TmdbPersonResponse =
        DefaultTmdbPersonNetworkDataSource(httpClient = clientAnswering(reply))
            .getPerson(id = 15440)
            .shouldBeInstanceOf<ApiResponse.Success<TmdbPersonResponse>>()
            .body

    private fun JsonElement.withNullValues(): JsonElement = when (this) {
        is JsonObject -> JsonObject(mapValues { it.value.withNullValues() })
        is JsonArray -> JsonArray(map { it.withNullValues() })
        else -> JsonNull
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
        const val PERSON_FIXTURE = "tmdb/person/success.json"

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
