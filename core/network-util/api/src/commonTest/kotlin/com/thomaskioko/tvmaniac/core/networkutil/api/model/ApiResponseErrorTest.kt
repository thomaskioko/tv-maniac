package com.thomaskioko.tvmaniac.core.networkutil.api.model

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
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
    fun `should keep the timeout and its cause given a request times out`() {
        val socketClosed = IllegalStateException("socket closed")
        val error = ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Timeout, cause = socketClosed)

        val exception = error.toException()

        exception.shouldBeInstanceOf<ApiNetworkException>()
        exception.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Timeout
        exception.message shouldBe "Network failure: Timeout"
        exception.cause shouldBeSameInstanceAs socketClosed
    }

    @Test
    fun `should report a lost connection with the offline message given the device is offline`() {
        val error = ApiResponse.Error.OfflineError(errorMessage = "No signal")

        val exception = error.toException()

        exception.shouldBeInstanceOf<ApiNetworkException>()
        exception.kind shouldBe ApiResponse.Error.NetworkFailure.Kind.Connectivity
        exception.message shouldBe "No signal"
        exception.cause shouldBe null
    }
}
