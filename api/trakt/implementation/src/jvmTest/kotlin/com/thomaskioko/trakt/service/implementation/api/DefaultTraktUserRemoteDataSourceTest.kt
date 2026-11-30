package com.thomaskioko.trakt.service.implementation.api

import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.IsAuthenticated
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenItemResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenSection
import com.thomaskioko.tvmaniac.trakt.api.model.TraktRemoveHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test

class DefaultTraktUserRemoteDataSourceTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var capturedMethod: HttpMethod? = null
    private var capturedPath: String? = null
    private var capturedBody: String? = null
    private var capturedType: String? = null
    private var capturedPage: String? = null
    private var capturedLimit: String? = null

    private fun createDataSource(content: String): DefaultTraktUserRemoteDataSource {
        val engine = MockEngine { request ->
            capturedMethod = request.method
            capturedPath = request.url.encodedPath
            capturedBody = request.body.toByteArray().decodeToString()
            capturedType = request.url.parameters["type"]
            capturedPage = request.url.parameters["page"]
            capturedLimit = request.url.parameters["limit"]
            respond(
                content = content,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(json = json) }
        }
        client.attributes.put(IsAuthenticated) { true }
        return DefaultTraktUserRemoteDataSource(httpClient = client)
    }

    @Test
    fun `should send a GET request with the show type page and limit given the dropped list is read`() = runTest {
        val dataSource = createDataSource(HIDDEN_SHOWS_RESPONSE)

        val response = dataSource.getHiddenShows(section = TraktHiddenSection.Dropped, page = 3, limit = 250)

        capturedMethod shouldBe HttpMethod.Get
        capturedPath shouldBe "/users/hidden/dropped"
        capturedType shouldBe "show"
        capturedPage shouldBe "3"
        capturedLimit shouldBe "250"
        response.shouldBeInstanceOf<ApiResponse.Success<List<TraktHiddenItemResponse>>>()
            .body.map { it.show?.ids?.tmdb } shouldBe listOf(1396L)
    }

    @Test
    fun `should send a POST request with the show ids to the dropped list given shows are added`() = runTest {
        val dataSource = createDataSource(ADD_RESPONSE)

        val response = dataSource.addHiddenShows(
            section = TraktHiddenSection.Dropped,
            shows = listOf(TraktShowIds(traktId = 101L), TraktShowIds(tmdbId = 1396L)),
        )

        capturedMethod shouldBe HttpMethod.Post
        capturedPath shouldBe "/users/hidden/dropped"
        json.parseToJsonElement(capturedBody!!) shouldBe json.parseToJsonElement(TWO_SHOWS_BODY)
        response.shouldBeInstanceOf<ApiResponse.Success<TraktAddHiddenShowsResponse>>().body.added.shows shouldBe 2
    }

    @Test
    fun `should send a POST request with the show ids to the calendar list given shows are added`() = runTest {
        val dataSource = createDataSource(ADD_RESPONSE)

        dataSource.addHiddenShows(
            section = TraktHiddenSection.Calendar,
            shows = listOf(TraktShowIds(traktId = 101L), TraktShowIds(tmdbId = 1396L)),
        )

        capturedMethod shouldBe HttpMethod.Post
        capturedPath shouldBe "/users/hidden/calendar"
        json.parseToJsonElement(capturedBody!!) shouldBe json.parseToJsonElement(TWO_SHOWS_BODY)
    }

    @Test
    fun `should send a POST request with the show ids to the remove path of the dropped list given shows are removed`() = runTest {
        val dataSource = createDataSource(REMOVE_RESPONSE)

        val response = dataSource.removeHiddenShows(
            section = TraktHiddenSection.Dropped,
            shows = listOf(TraktShowIds(traktId = 101L), TraktShowIds(tmdbId = 1396L)),
        )

        capturedMethod shouldBe HttpMethod.Post
        capturedPath shouldBe "/users/hidden/dropped/remove"
        json.parseToJsonElement(capturedBody!!) shouldBe json.parseToJsonElement(TWO_SHOWS_BODY)
        response.shouldBeInstanceOf<ApiResponse.Success<TraktRemoveHiddenShowsResponse>>().body.deleted.shows shouldBe 2
    }

    @Test
    fun `should send a POST request with the show ids to the remove path of the calendar list given shows are removed`() = runTest {
        val dataSource = createDataSource(REMOVE_RESPONSE)

        dataSource.removeHiddenShows(
            section = TraktHiddenSection.Calendar,
            shows = listOf(TraktShowIds(traktId = 101L), TraktShowIds(tmdbId = 1396L)),
        )

        capturedMethod shouldBe HttpMethod.Post
        capturedPath shouldBe "/users/hidden/calendar/remove"
        json.parseToJsonElement(capturedBody!!) shouldBe json.parseToJsonElement(TWO_SHOWS_BODY)
    }

    private companion object {
        private const val TWO_SHOWS_BODY = """{"shows":[{"ids":{"trakt":101}},{"ids":{"tmdb":1396}}]}"""
        private const val HIDDEN_SHOWS_RESPONSE = """
            [{"hidden_at":"2025-02-01T00:00:00.000Z","type":"show",
              "show":{"title":"Breaking Bad","ids":{"trakt":1388,"tmdb":1396}}}]
        """
        private const val ADD_RESPONSE = """
            {"added":{"shows":2},"not_found":{"shows":[]}}
        """
        private const val REMOVE_RESPONSE = """
            {"deleted":{"shows":2},"not_found":{"shows":[]}}
        """
    }
}
