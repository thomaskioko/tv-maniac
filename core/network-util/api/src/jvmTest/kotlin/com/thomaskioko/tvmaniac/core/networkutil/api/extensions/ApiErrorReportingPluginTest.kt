package com.thomaskioko.tvmaniac.core.networkutil.api.extensions

import com.thomaskioko.tvmaniac.core.connectivity.testing.FakeInternetConnectionChecker
import com.thomaskioko.tvmaniac.core.logger.ReportedFailure
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiClientErrorException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiFailure
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiFailureKind
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiSerializationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiServerErrorException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiUnknownFailureException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.HttpExceptions
import com.thomaskioko.tvmaniac.core.networkutil.api.model.NoInternetException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toLogMessage
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponsePipeline
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.headersOf
import io.ktor.http.isSuccess
import io.ktor.http.path
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonObject
import java.net.ConnectException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test

class ApiErrorReportingPluginTest {

    private val reported = mutableListOf<Pair<ApiFailure, Throwable>>()

    private fun createClient(engine: MockEngine, maxRetries: Int = 0): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) { json() }

        install(ApiErrorReportingPlugin) {
            service = ApiService.Trakt
            onFailure = { failure, throwable -> reported.add(failure to throwable) }
        }

        if (maxRetries > 0) {
            install(HttpRequestRetry) {
                retryIf(maxRetries) { _, httpResponse -> httpResponse.status.value in 500..599 }
                constantDelay(millis = 1)
            }
        }
    }

    private suspend fun HttpClient.requestTestPath(): ApiResponse<JsonObject> = safeRequest {
        url { path("test") }
        method = HttpMethod.Get
    }

    @Test
    fun `should not report failure given successful response`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = loadJson("success_response.json"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).requestTestPath()

        reported.shouldBeEmpty()
    }

    @Test
    fun `should report failure given error response`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.BadRequest,
                content = loadJson("error_response.json"),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).requestTestPath()

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.service shouldBe ApiService.Trakt
        failure.method shouldBe "GET"
        failure.endpointTemplate shouldBe "test"
        failure.status shouldBe 400
        failure.kind shouldBe ApiFailureKind.Unexpected
        throwable.shouldBeInstanceOf<ApiClientErrorException>()
        throwable.code shouldBe 400
    }

    @Test
    fun `should report failure given response validator throws`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = loadJson("error_response.json"),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json() }

            install(ApiErrorReportingPlugin) {
                service = ApiService.Trakt
                onFailure = { failure, throwable -> reported.add(failure to throwable) }
            }

            HttpResponseValidator {
                validateResponse { response ->
                    if (!response.status.isSuccess()) {
                        throw HttpExceptions(
                            response = response,
                            failureReason = "${response.status.value} Server Error",
                            cachedResponseText = response.bodyAsText(),
                        )
                    }
                }
            }
        }

        val result = client.requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Error.HttpError<JsonObject>>()
        reported.size shouldBe 1
        val (failure, _) = reported.first()
        failure.status shouldBe 500
        failure.kind shouldBe ApiFailureKind.Unexpected
    }

    @Test
    fun `should report failure once given retries are exhausted`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = loadJson("error_response.json"),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine, maxRetries = 2).requestTestPath()

        reported.size shouldBe 1
        reported.first().first.status shouldBe 500
    }

    @Test
    fun `should not report failure given response recovers after retry`() = runTest {
        var attempts = 0
        val engine = MockEngine { _ ->
            attempts++
            if (attempts == 1) {
                respondError(
                    status = HttpStatusCode.InternalServerError,
                    content = loadJson("error_response.json"),
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            } else {
                respond(
                    content = loadJson("success_response.json"),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }

        val result = createClient(engine, maxRetries = 2).requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Success<JsonObject>>()
        reported.shouldBeEmpty()
    }

    @Test
    fun `should report failure given request times out`() = runTest {
        val engine = MockEngine { _ ->
            throw HttpRequestTimeoutException(url = "http://test/test", timeoutMillis = 1_000L)
        }

        val result = createClient(engine).requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.status shouldBe null
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
    }

    @Test
    fun `should report failure given malformed response body`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """not json""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val result = createClient(engine).requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Error.SerializationError>()
        reported.size shouldBe 1
        val (failure, _) = reported.first()
        failure.status shouldBe 200
        failure.kind shouldBe ApiFailureKind.Unexpected
    }

    @Test
    fun `should report an unreadable body given a web page in place of JSON`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "<html></html>",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/html"),
            )
        }

        createClient(engine).requestTestPath()

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Unexpected
        throwable.shouldBeInstanceOf<ApiSerializationException>()
        throwable.message shouldBe "Trakt GET test 200 NoTransformationFoundException"
    }

    @Test
    fun `should report an unreadable body given null in place of an object`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "null",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).safeRequest<List<String>> { url { path("test") } }

        reported.size shouldBe 1
        reported.first().second.shouldBeInstanceOf<ApiSerializationException>()
    }

    @Test
    fun `should report nothing given null for an optional body`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "null",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).request { url { path("test") } }.body<List<String>?>()

        reported.shouldBeEmpty()
    }

    @Test
    fun `should report a failed status once given its body does not deserialize`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = """not json""",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).requestTestPath()

        reported.size shouldBe 1
        val (failure, _) = reported.first()
        failure.status shouldBe 401
        failure.kind shouldBe ApiFailureKind.Expected
    }

    @Test
    fun `should report failure as expected given device is offline`() = runTest {
        val engine = MockEngine { _ -> throw NoInternetException }

        val result = createClient(engine).requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Error.OfflineError>()
        reported.size shouldBe 1
        reported.first().first.kind shouldBe ApiFailureKind.Expected
    }

    @Test
    fun `should report one expected failure given the offline check stops the request`() = runTest {
        val engine = MockEngine { _ -> respond("{}") }
        val client = createClient(engine).config {
            install(InternetConnectionPlugin) {
                internetConnectionChecker = FakeInternetConnectionChecker(connected = false)
            }
            install(DefaultRequest) { url("https://api.trakt.tv/") }
        }

        val result = client.requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Error.OfflineError>()
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Expected
        failure.endpointTemplate shouldBe "test"
        throwable shouldBe NoInternetException
    }

    @Test
    fun `should report failure as expected given user is not authenticated`() = runTest {
        val engine = MockEngine { _ -> throw AuthenticationException(message = "User is not authenticated") }

        val result = createClient(engine).requestTestPath()

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
        reported.size shouldBe 1
        reported.first().first.kind shouldBe ApiFailureKind.Expected
    }

    @Test
    fun `should not report failure given request is cancelled`() = runTest {
        val engine = MockEngine { _ -> throw CancellationException("cancelled by test") }
        val client = createClient(engine)

        shouldThrow<CancellationException> {
            client.safeRequest<JsonObject> {
                url { path("test") }
                method = HttpMethod.Get
            }
        }

        reported.shouldBeEmpty()
    }

    @Test
    fun `should strip numeric ids and the query string from the endpoint template`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.BadRequest,
                content = loadJson("error_response.json"),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json() }
            install(ApiErrorReportingPlugin) {
                service = ApiService.Trakt
                onFailure = { failure, throwable -> reported.add(failure to throwable) }
            }
        }

        client.safeRequest<JsonObject> {
            url {
                path("shows", "1234", "seasons", "5")
                parameters.append("access_token", "super-secret-token")
            }
            method = HttpMethod.Get
        }

        reported.size shouldBe 1
        val failure = reported.first().first
        failure.endpointTemplate shouldBe "shows/{id}/seasons/{id}"
        failure.endpointTemplate.shouldNotContain("access_token")
        failure.endpointTemplate.shouldNotContain("super-secret-token")
        failure.endpointTemplate.shouldNotContain("?")
    }

    private fun HttpRequestBuilder.accountRequest() {
        url {
            protocol = URLProtocol.HTTPS
            host = "api.trakt.tv"
            path("users", "jane-doe", "lists")
            parameters.append("access_token", "super-secret-token")
        }
        method = HttpMethod.Get
    }

    @Test
    fun `should report a message with the endpoint template given a failed status on a user endpoint`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = "",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        createClient(engine).safeRequest<JsonObject> { accountRequest() }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.endpointTemplate shouldBe "users/{user}/lists"
        throwable.shouldBeInstanceOf<ApiHttpException>()
        throwable.message shouldBe "Trakt GET users/{user}/lists 500"
        throwable.message.shouldContain("users/{user}/lists")
        throwable.message.shouldNotContain("jane-doe")
        throwable.message.shouldNotContain("api.trakt.tv")
        throwable.message.shouldNotContain("super-secret-token")
    }

    private fun Throwable.shouldCarryNoAccountDetails() {
        cause.shouldBeNull()
        val text = message.orEmpty()
        text.shouldNotContain("jane-doe")
        text.shouldNotContain("api.trakt.tv")
        text.shouldNotContain("super-secret-token")
        text.shouldNotContain("access_token")
        text.shouldNotContain("hidden-body")
    }

    @Test
    fun `should report a network exception without a cause given a request timeout`() = runTest {
        val engine = MockEngine { _ ->
            throw HttpRequestTimeoutException(url = "https://api.trakt.tv/users/jane-doe/lists?access_token=super-secret-token", timeoutMillis = 1_000L)
        }
        val client = createClient(engine)

        shouldThrow<HttpRequestTimeoutException> { client.request { accountRequest() } }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
        throwable.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        throwable.message shouldBe "Trakt GET users/{user}/lists HttpRequestTimeoutException"
        throwable.shouldCarryNoAccountDetails()
    }

    @Test
    fun `should report a network exception without a cause given a connect failure`() = runTest {
        val engine = MockEngine { _ ->
            throw ConnectException("Connection refused: https://api.trakt.tv/users/jane-doe/lists?access_token=super-secret-token")
        }
        val client = createClient(engine)

        shouldThrow<ConnectException> { client.request { accountRequest() } }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
        throwable.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Connectivity
        throwable.message shouldBe "Trakt GET users/{user}/lists ConnectException"
        throwable.shouldCarryNoAccountDetails()
    }

    @Test
    fun `should report a connection failure as expected given the network connection is lost`() = runTest {
        val engine = MockEngine { _ -> throw IOException("The network connection was lost") }

        val response = createClient(engine).requestTestPath()

        response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        response.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Connectivity
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.status shouldBe null
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
        throwable.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Connectivity
    }

    @Test
    fun `should report a timeout as expected given the connection is not opened in time`() = runTest {
        val engine = MockEngine { _ -> throw ConnectTimeoutException("Connect timeout") }

        val response = createClient(engine).requestTestPath()

        response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        response.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.status shouldBe null
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
        throwable.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
    }

    @Test
    fun `should report a timeout as expected given the server stops answering`() = runTest {
        val engine = MockEngine { _ -> throw SocketTimeoutException("Socket timeout") }

        val response = createClient(engine).requestTestPath()

        response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        response.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.status shouldBe null
        failure.kind shouldBe ApiFailureKind.Expected
        throwable.shouldBeInstanceOf<ApiNetworkException>()
        throwable.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
    }

    @Test
    fun `should report an unknown failure as unexpected given an error that is not a connection failure`() = runTest {
        val engine = MockEngine { _ -> throw IllegalStateException("broken") }

        val response = createClient(engine).requestTestPath()

        response.shouldBeInstanceOf<ApiResponse.Error.NetworkFailure>()
        response.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Unknown
        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Unexpected
        throwable.shouldBeInstanceOf<ApiUnknownFailureException>()
        throwable.message shouldBe "Trakt GET test IllegalStateException"
    }

    @Test
    fun `should report an unknown failure given the response body cannot be received`() = runTest {
        val engine = MockEngine { _ -> respond(content = "{}", status = HttpStatusCode.OK) }
        val client = createClient(engine)
        client.responsePipeline.intercept(HttpResponsePipeline.Transform) { throw IllegalStateException("broken") }

        client.requestTestPath()

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Unexpected
        throwable.shouldBeInstanceOf<ApiUnknownFailureException>()
    }

    @Test
    fun `should mark no report of the client as already reported given a failed status`() = runTest {
        val engine = MockEngine { _ -> respondError(status = HttpStatusCode.InternalServerError) }

        createClient(engine).requestTestPath()

        val throwable = reported.first().second
        throwable.shouldBeInstanceOf<ReportedFailure>()
        throwable.isReported shouldBe false
    }

    @Test
    fun `should report a serialization exception without a body given an undecodable response`() = runTest {
        val engine = MockEngine { _ ->
            respond(
                content = "hidden-body jane-doe not json",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = createClient(engine)

        shouldThrow<ContentConvertException> { client.request { accountRequest() }.body<JsonObject>() }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.kind shouldBe ApiFailureKind.Unexpected
        throwable.shouldBeInstanceOf<ApiSerializationException>()
        throwable.message.shouldStartWith("Trakt GET ")
        throwable.message.shouldEndWith("users/{user}/lists 200 JsonConvertException")
        throwable.shouldCarryNoAccountDetails()
    }

    @Test
    fun `should report no response text in the message and the log line given a failed status with a username in its body`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = "Internal error for user jane-doe",
                headers = headersOf(HttpHeaders.ContentType, "text/plain"),
            )
        }

        createClient(engine).safeRequest<JsonObject> { accountRequest() }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        throwable.shouldBeInstanceOf<ApiHttpException>()
        throwable.message shouldBe "Trakt GET users/{user}/lists 500"
        failure.toLogMessage() shouldBe "Trakt GET users/{user}/lists 500"
        throwable.message.shouldNotContain("Internal error")
        failure.toLogMessage().shouldNotContain("Internal error")
    }

    @Test
    fun `should report no response text in the message and the log line given a response exception with a username in its body`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = "Internal error for user jane-doe",
                headers = headersOf(HttpHeaders.ContentType, "text/plain"),
            )
        }
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ApiErrorReportingPlugin) {
                service = ApiService.Trakt
                onFailure = { failure, throwable -> reported.add(failure to throwable) }
            }
        }

        shouldThrow<ServerResponseException> { client.request { accountRequest() } }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        throwable.shouldBeInstanceOf<ApiHttpException>()
        throwable.message shouldBe "Trakt GET users/{user}/lists 500"
        failure.toLogMessage() shouldBe "Trakt GET users/{user}/lists 500"
        throwable.message.shouldNotContain("Internal error")
        failure.toLogMessage().shouldNotContain("Internal error")
    }

    @Test
    fun `should report an http exception with its status given a response exception`() = runTest {
        val engine = MockEngine { _ ->
            respondError(
                status = HttpStatusCode.InternalServerError,
                content = "hidden-body",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ApiErrorReportingPlugin) {
                service = ApiService.Trakt
                onFailure = { failure, throwable -> reported.add(failure to throwable) }
            }
        }

        shouldThrow<ServerResponseException> { client.request { accountRequest() } }

        reported.size shouldBe 1
        val (failure, throwable) = reported.first()
        failure.status shouldBe 500
        throwable.shouldBeInstanceOf<ApiServerErrorException>()
        throwable.code shouldBe 500
        throwable.cause.shouldBeNull()
        throwable.message.shouldContain("Trakt GET users/{user}/lists 500")
        throwable.message.shouldNotContain("jane-doe")
        throwable.message.shouldNotContain("api.trakt.tv")
        throwable.message.shouldNotContain("super-secret-token")
    }
}
