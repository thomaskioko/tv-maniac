package com.thomaskioko.trakt.service.implementation.api

import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.IsAuthenticated
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test

class DefaultTraktSyncRemoteDataSourceTest {

    private fun createDataSource(responseHeaders: Map<String, String>): DefaultTraktSyncRemoteDataSource {
        val engine = MockEngine {
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                    responseHeaders.forEach { (name, value) -> append(name, value) }
                },
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(json = Json { ignoreUnknownKeys = true }) }
        }
        client.attributes.put(IsAuthenticated) { true }
        return DefaultTraktSyncRemoteDataSource(httpClient = client)
    }

    @Test
    fun `should return the page count given the response has the page count header`() = runTest {
        val dataSource = createDataSource(mapOf("X-Pagination-Page-Count" to "3"))

        val response = dataSource.getWatchedShows(page = 1, limit = 100, extended = "progress")

        response.shouldBeInstanceOf<ApiResponse.Success<*>>().pageCount shouldBe 3
    }

    @Test
    fun `should return no page count given the response has no page count header`() = runTest {
        val dataSource = createDataSource(emptyMap())

        val response = dataSource.getWatchedShows(page = 1, limit = 100, extended = "progress")

        response.shouldBeInstanceOf<ApiResponse.Success<*>>().pageCount.shouldBeNull()
    }
}
