package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test

internal class DefaultTmdbShowsNetworkDataSourceTest {

    @Test
    fun `should return an error given tmdb answers the find request with an error status`() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"status_code":7,"status_message":"Invalid API key: You must be granted a valid key.","success":false}""",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val dataSource = DefaultTmdbShowsNetworkDataSource(
            httpClient = tmdbHttpClient(
                tmdbAccessToken = "token",
                json = Json { ignoreUnknownKeys = true },
                httpClientEngine = engine,
                kermitLogger = FakeLogger(),
                internetConnectionChecker = FakeInternetConnectionChecker(),
            ),
        )

        val response = dataSource.findShowByExternalId(externalId = "tt1234567", source = "imdb_id")

        response.shouldBeInstanceOf<ApiResponse.Error<*>>()
    }
}
