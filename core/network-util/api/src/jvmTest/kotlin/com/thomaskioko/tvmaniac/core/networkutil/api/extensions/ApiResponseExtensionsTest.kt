package com.thomaskioko.tvmaniac.core.networkutil.api.extensions

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.flatMap
import com.thomaskioko.tvmaniac.core.networkutil.api.model.map
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.path
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test

class ApiResponseExtensionsTest {

    private fun createClient(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) { json() }
        expectSuccess = true
    }

    @Test
    fun `should return Success given successful response`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Success<JsonObject>>()
        result.body["id"]!!.jsonPrimitive.long shouldBe 1L
        result.body["name"]!!.jsonPrimitive.content shouldBe "test"
    }

    @Test
    fun `should return the page count given the response has the page count header`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType to listOf("application/json"),
                    "X-Pagination-Page-Count" to listOf("4"),
                ),
            )
        }
        val client = createClient(engine)

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        response.shouldBeInstanceOf<ApiResponse.Success<JsonObject>>().pageCount shouldBe 4
    }

    @Test
    fun `should keep the page count given a response is mapped`() {
        ApiResponse.Success(body = 2, pageCount = 4).map { value -> value * 2 } shouldBe
            ApiResponse.Success(body = 4, pageCount = 4)
    }

    @Test
    fun `should return the next response given the first response is a success`() = runTest {
        val nextResponse = ApiResponse.Success(body = 2).flatMap { value -> ApiResponse.Success(value * 3) }

        nextResponse shouldBe ApiResponse.Success(body = 6)
    }

    @Test
    fun `should return the first failure without the next request given the first response fails`() = runTest {
        var requests = 0
        val failure = ApiResponse.Error.HttpError<Int>(code = 500, errorBody = null, errorMessage = null)

        val failedResponse = failure.flatMap { value ->
            requests++
            ApiResponse.Success(value)
        }

        failedResponse shouldBe ApiResponse.Error.HttpError<Int>(code = 500, errorBody = null, errorMessage = null)
        requests shouldBe 0
    }

    @Test
    fun `should return HttpError given client error response`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.BadRequest,
                content = loadJson("error_response.json"),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        result.code shouldBe 400
    }

    private fun createClientWithoutValidator(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) { json() }
    }

    @Test
    fun `should return an HTTP error with the status code given a 401 that the client does not check`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """{"error":"invalid_grant"}""",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClientWithoutValidator(engine)

        val response: ApiResponse<Unit> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Put
        }

        val error = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<Unit>>()
        error.code shouldBe 401
        error.errorBody shouldBe """{"error":"invalid_grant"}"""
        error.errorMessage shouldBe "HTTP 401"
    }

    @Test
    fun `should return an HTTP error with the status code given a 503 that the client does not check`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "Service Unavailable",
                status = HttpStatusCode.ServiceUnavailable,
                headers = headersOf(HttpHeaders.ContentType, "text/plain"),
            )
        }
        val client = createClientWithoutValidator(engine)

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val error = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        error.code shouldBe 503
        error.errorBody shouldBe "Service Unavailable"
    }

    @Test
    fun `should return an HTTP error with the status code given a 302 that the client does not follow`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "moved",
                status = HttpStatusCode.Found,
                headers = headersOf(HttpHeaders.Location, "https://example.com/elsewhere"),
            )
        }
        val client = createClientWithoutValidator(engine)

        val response: ApiResponse<Unit> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Post
        }

        val error = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<Unit>>()
        error.code shouldBe 302
        error.errorBody shouldBe "moved"
    }

    @Test
    fun `should return SerializationError given malformed response body`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """not json""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Error.SerializationError>()
    }

    @Test
    fun `should return NetworkFailure Unknown given unexpected exception`() = runTest {
        val boom = RuntimeException("network failure")
        val engine = MockEngine { _ ->
            throw boom
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val failure = result.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        failure.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Unknown
        failure.cause shouldBe boom
    }

    @Test
    fun `should return NetworkFailure Timeout given HttpRequestTimeoutException`() = runTest {
        val engine = MockEngine { _ ->
            throw HttpRequestTimeoutException(url = "http://test/test", timeoutMillis = 1_000L)
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json() }
            install(HttpTimeout) {
                requestTimeoutMillis = 1_000L
            }
            expectSuccess = true
        }

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val failure = result.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        failure.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
    }

    @Test
    fun `should return a connectivity failure given the connection to the server fails`() = runTest {
        val connectionFailure = IOException("Connection reset")
        val engine = MockEngine { _ -> throw connectionFailure }
        val client = createClient(engine)

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val failure = response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        failure.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Connectivity
        failure.cause shouldBe connectionFailure
        failure.toSyncError() shouldBe SyncError.Retryable.NetworkError()
    }

    @Test
    fun `should return a timeout failure given the connection to the server times out`() = runTest {
        val engine = MockEngine { _ -> throw ConnectTimeoutException("Connect timed out") }
        val client = createClient(engine)

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val failure = response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        failure.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        failure.toSyncError() shouldBe SyncError.Retryable.Timeout()
    }

    @Test
    fun `should return a timeout failure given the server does not answer in time`() = runTest {
        val engine = MockEngine { _ -> throw SocketTimeoutException("Read timed out") }
        val client = createClient(engine)

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        val failure = response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        failure.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        failure.toSyncError() shouldBe SyncError.Retryable.Timeout()
    }

    @Test
    fun `should propagate CancellationException instead of swallowing it`() = runTest {
        val engine = MockEngine { _ ->
            throw CancellationException("cancelled by test")
        }
        val client = createClient(engine)

        shouldThrow<CancellationException> {
            client.safeRequest<JsonObject> {
                url { path("test") }
                method = HttpMethod.Get
            }
        }
    }

    @Test
    fun `should return Unauthenticated given AuthenticationException is thrown`() = runTest {
        val engine = MockEngine { _ ->
            throw AuthenticationException(message = "User is not authenticated")
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
    }

    @Test
    fun `should return HttpError given unauthorized response`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.Unauthorized,
                content = """{"error":"unauthorized"}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        result.code shouldBe 401
    }

    @Test
    fun `should set RequiresAuth attribute given authSafeRequest is used`() = runTest {
        var capturedRequiresAuth: Boolean? = null
        val engine = MockEngine { request ->
            capturedRequiresAuth = request.attributes.getOrNull(RequiresAuth)
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)
        client.attributes.put(IsAuthenticated) { true }

        client.authSafeRequest<JsonObject> {
            url { path("test") }
            method = HttpMethod.Get
        }

        capturedRequiresAuth shouldBe true
    }

    @Test
    fun `should return Unauthenticated given IsAuthenticated attribute is missing`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.authSafeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
        engine.requestHistory.size shouldBe 0
    }

    @Test
    fun `should return Unauthenticated given user is not logged in`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)
        client.attributes.put(IsAuthenticated) { false }

        val result: ApiResponse<JsonObject> = client.authSafeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
        engine.requestHistory.size shouldBe 0
    }

    @Test
    fun `should proceed with request given user is authenticated`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)
        client.attributes.put(IsAuthenticated) { true }

        val result: ApiResponse<JsonObject> = client.authSafeRequest {
            url { path("test") }
            method = HttpMethod.Get
        }

        result.shouldBeInstanceOf<ApiResponse.Success<JsonObject>>()
        engine.requestHistory.size shouldBe 1
    }

    @Test
    fun `should transform body given Success response is mapped`() {
        val result = ApiResponse.Success(2).map { value -> value * 2 }

        val success = result.shouldBeInstanceOf<ApiResponse.Success<Int>>()
        success.body shouldBe 4
    }

    @Test
    fun `should preserve Unauthenticated given response is mapped`() {
        val response: ApiResponse<Int> = ApiResponse.Unauthenticated

        response.map { value -> value * 2 }.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
    }

    @Test
    fun `should preserve HttpError and code given response is mapped`() {
        val response: ApiResponse<Int> =
            ApiResponse.Error.HttpError(code = 404, errorBody = "missing", errorMessage = "not found")

        val error = response.map { value -> value * 2 }
            .shouldBeInstanceOf<ApiResponse.Error.HttpError<Int>>()
        error.code shouldBe 404
        error.errorBody shouldBe "missing"
    }

    @Test
    fun `should give an error message without the URL and the body given a client error answer`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.NotFound,
                content = """{"error":"user jane-doe not found"}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        val result: ApiResponse<JsonObject> = client.safeRequest {
            url {
                host = "api.trakt.tv"
                path("users", "jane-doe", "watched")
            }
            method = HttpMethod.Get
        }

        val error = result.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        error.errorMessage shouldBe "HTTP 404"
        error.errorMessage.orEmpty() shouldNotContain "jane-doe"
        error.errorBody shouldBe """{"error":"user jane-doe not found"}"""
    }

    @Test
    fun `should name the service on the error given the client has a service`() = runTest {
        val engine = MockEngine { _ -> respondError(status = HttpStatusCode.NotFound) }
        val client = createClient(engine).also { it.attributes.put(Service, ApiService.Tmdb) }

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("tv", "1") }
            method = HttpMethod.Get
        }

        val error = response.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        error.service shouldBe ApiService.Tmdb
        error.toSyncError() shouldBe SyncError.Permanent.NotFound(message = "HTTP 404", service = ApiService.Tmdb)
    }

    @Test
    fun `should name the service on the network error given the client has a service`() = runTest {
        val engine = MockEngine { _ -> throw IOException("Connection reset") }
        val client = createClient(engine).also { it.attributes.put(Service, ApiService.Trakt) }

        val response: ApiResponse<JsonObject> = client.safeRequest {
            url { path("sync", "history") }
            method = HttpMethod.Get
        }

        response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>().service shouldBe ApiService.Trakt
    }
}
