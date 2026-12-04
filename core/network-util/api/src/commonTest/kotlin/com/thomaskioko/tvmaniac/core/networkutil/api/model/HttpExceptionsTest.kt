package com.thomaskioko.tvmaniac.core.networkutil.api.model

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class HttpExceptionsTest {

    @Test
    fun `should leave the server reason phrase out of the message given a reason phrase with a username`() = runTest {
        val client = HttpClient(MockEngine { respond(content = "", status = HttpStatusCode(404, "User jane-doe not found")) })

        val exception = HttpExceptions(
            response = client.get("https://example.com/users"),
            failureReason = "Endpoint not found.",
            cachedResponseText = "",
        )

        exception.message shouldNotContain "jane-doe"
    }

    @Test
    fun `should write the standard status description given a status code`() = runTest {
        val client = HttpClient(MockEngine { respond(content = "", status = HttpStatusCode(404, "User jane-doe not found")) })

        val exception = HttpExceptions(
            response = client.get("https://example.com/users"),
            failureReason = "Endpoint not found.",
            cachedResponseText = "",
        )

        exception.message shouldBe "Status: 404 Not Found Failure: Endpoint not found."
    }
}
