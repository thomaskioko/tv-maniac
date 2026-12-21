package com.thomaskioko.tvmaniac.core.networkutil.api.model

import com.thomaskioko.tvmaniac.core.logger.ReportedFailure
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

internal class ApiResponseErrorTest {

    @Test
    fun `should keep the status code and the server message given an HTTP error`() {
        val error = ApiResponse.Error.HttpError<Unit>(code = 500, errorBody = null, errorMessage = "boom")

        val exception = error.toException()

        exception.shouldBeInstanceOf<ApiHttpException>()
        exception.code shouldBe 500
        exception.message shouldBe "HTTP 500: boom"
    }

    @Test
    fun `should keep the parse error given a response that cannot be parsed`() {
        val error = ApiResponse.Error.SerializationError(message = "bad json", errorMessage = "unexpected token")

        val exception = error.toException()

        exception.shouldBeInstanceOf<ApiSerializationException>()
        exception.message shouldBe "Serialization error: bad json"
    }

    @Test
    fun `should name the service and the status once given an HTTP error without a server message`() {
        val error = ApiResponse.Error.HttpError<Unit>(
            code = 404,
            errorBody = null,
            errorMessage = "HTTP 404",
            service = ApiService.Tmdb,
        )

        error.toException().message shouldBe "TMDB HTTP 404"
    }

    @Test
    fun `should count as reported given the error names its service`() {
        val http = ApiResponse.Error.HttpError<Unit>(code = 500, errorBody = null, errorMessage = null, service = ApiService.Tmdb)
        val parse = ApiResponse.Error.SerializationError(message = null, errorMessage = null, service = ApiService.Trakt)
        val network = ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Unknown, service = ApiService.Simkl)

        listOf(http, parse, network).forEach { error ->
            (error.toException() as ReportedFailure).isReported shouldBe true
            SyncException(error.toSyncError()).isReported shouldBe true
        }
        NoInternetException.isReported shouldBe true
        val signedOut = shouldThrow<AuthenticationException> { ApiResponse.Unauthenticated.getOrThrow() }
        signedOut.isReported shouldBe true
    }

    @Test
    fun `should not count as reported given the app raised the error itself`() {
        SyncException(SyncError.Permanent.NotFound("2 shows could not be added to your list.")).isReported shouldBe false
        AuthenticationException("No active sync provider").isReported shouldBe false
    }

    @Test
    fun `should name the class of the cause without its URL given a request times out`() {
        val socketClosed = IllegalStateException("Socket timeout [url=https://api.themoviedb.org/3/tv/1?api_key=secret]")
        val error = ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, cause = socketClosed)

        val exception = error.toException()

        exception.shouldBeInstanceOf<ApiNetworkException>()
        exception.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        exception.message shouldBe "Network failure: Timeout (IllegalStateException)"
        exception.cause shouldBe null
    }

    @Test
    fun `should throw the offline exception given the device is offline`() {
        val error = ApiResponse.Error.OfflineError(errorMessage = "No signal")

        error.toException() shouldBe NoInternetException
    }
}
