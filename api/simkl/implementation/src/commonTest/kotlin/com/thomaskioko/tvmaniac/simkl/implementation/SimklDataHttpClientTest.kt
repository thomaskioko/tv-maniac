package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.safeRequest
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test

internal class SimklDataHttpClientTest {

    @Test
    fun `should return an error with the status code given the server answers with a 404`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """{"error":"not_found"}""",
                status = HttpStatusCode.NotFound,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = simklDataHttpClient(
            json = Json { ignoreUnknownKeys = true },
            httpClientEngine = engine,
            kermitLogger = FakeLogger(),
            internetConnectionChecker = FakeInternetConnectionChecker(),
        )

        val response: ApiResponse<Unit> = client.safeRequest { url("/calendar/all.json") }

        response.shouldBeInstanceOf<ApiResponse.Error.HttpError<Unit>>().code shouldBe 404
    }
}
