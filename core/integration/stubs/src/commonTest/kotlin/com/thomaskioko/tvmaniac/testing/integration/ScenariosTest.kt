package com.thomaskioko.tvmaniac.testing.integration

import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class ScenariosTest {

    @Test
    fun `should answer the first activities request and fail each later one given the authenticated Trakt scenario`() = runTest {
        val handler = MockEngineHandler()
        Scenarios.apply(handler, Scenarios.AUTHENTICATED_TRAKT)
        val client = mockClient(handler)

        val first = client.get("https://api.trakt.tv/sync/last_activities")
        val second = client.get("https://api.trakt.tv/sync/last_activities")
        val third = client.get("https://api.trakt.tv/sync/last_activities")

        first.status shouldBe HttpStatusCode.OK
        second.status shouldBe HttpStatusCode.Forbidden
        third.status shouldBe HttpStatusCode.Forbidden
    }

    private fun mockClient(handler: MockEngineHandler): HttpClient =
        HttpClient(MockEngine { request -> handler.handle(this, request) })
}
