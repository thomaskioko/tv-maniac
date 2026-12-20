package com.thomaskioko.tvmaniac.core.networkutil.model

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.isPermanent
import com.thomaskioko.tvmaniac.core.networkutil.api.model.isRetryable
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

internal class SyncErrorTest {

    @Test
    fun `should classify 401 as AuthenticationFailed`() {
        val error = ApiResponse.Error.HttpError<Unit>(401, null, "Unauthorized")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.AuthenticationFailed>()
        result.message shouldBe "Unauthorized"
    }

    @Test
    fun `should classify 403 as Forbidden`() {
        val error = ApiResponse.Error.HttpError<Unit>(403, null, "Access denied")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.Forbidden>()
        result.message shouldBe "Access denied"
    }

    @Test
    fun `should classify 404 as NotFound`() {
        val error = ApiResponse.Error.HttpError<Unit>(404, null, "Not found")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.NotFound>()
        result.message shouldBe "Not found"
    }

    @Test
    fun `should classify 408 as Timeout`() {
        val error = ApiResponse.Error.HttpError<Unit>(408, null, "Request timeout")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.Timeout>()
        result.message shouldBe "Request timeout"
    }

    @Test
    fun `should classify 429 as RateLimited`() {
        val error = ApiResponse.Error.HttpError<Unit>(429, null, "Rate limit exceeded")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.RateLimited>()
        result.message shouldBe "Rate limit exceeded"
    }

    @Test
    fun `should classify Trakt 420 as AccountLimitExceeded`() {
        val error = ApiResponse.Error.HttpError<Unit>(420, null, "Account limit reached")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.AccountLimitExceeded>()
        result.message shouldBe "Account limit reached"
    }

    @Test
    fun `should classify 500 as ServerError`() {
        val error = ApiResponse.Error.HttpError<Unit>(500, null, "Internal server error")

        val result = error.toSyncError()

        val serverError = result.shouldBeInstanceOf<SyncError.Retryable.ServerError>()
        serverError.message shouldBe "Internal server error"
        serverError.statusCode shouldBe 500
    }

    @Test
    fun `should classify 502 as ServerError`() {
        val error = ApiResponse.Error.HttpError<Unit>(502, null, "Bad gateway")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.ServerError>()
    }

    @Test
    fun `should classify 503 as ServerError`() {
        val error = ApiResponse.Error.HttpError<Unit>(503, null, "Service unavailable")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.ServerError>()
    }

    @Test
    fun `should classify unknown HTTP code as Unknown`() {
        val error = ApiResponse.Error.HttpError<Unit>(418, null, "I'm a teapot")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Unknown>()
        result.message shouldBe "I'm a teapot"
    }

    @Test
    fun `should use default message given null error message`() {
        val error = ApiResponse.Error.HttpError<Unit>(500, null, null)

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.ServerError>()
        result.message shouldBe "HTTP Error 500"
    }

    @Test
    fun `should classify SerializationError as InvalidData`() {
        val error = ApiResponse.Error.SerializationError("Parse failed", "Invalid JSON")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.InvalidData>()
        result.message shouldBe "Parse failed"
    }

    @Test
    fun `should use default message given SerializationError with null message`() {
        val error = ApiResponse.Error.SerializationError(null, null)

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Permanent.InvalidData>()
        result.message shouldBe "Failed to process data. Please try again."
    }

    @Test
    fun `should classify NetworkFailure Timeout as Retryable Timeout`() {
        val error = ApiResponse.Error.NetworkFailure(
            kind = ApiResponse.Error.NetworkFailure.Kind.Timeout,
        )

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.Timeout>()
    }

    @Test
    fun `should classify NetworkFailure Connectivity as Retryable NetworkError`() {
        val error = ApiResponse.Error.NetworkFailure(
            kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity,
        )

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should classify NetworkFailure Unknown as Unknown`() {
        val error = ApiResponse.Error.NetworkFailure(
            kind = ApiResponse.Error.NetworkFailure.Kind.Unknown,
        )

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Unknown>()
    }

    @Test
    fun `should classify the error as offline given the device has no connection`() {
        val error = ApiResponse.Error.OfflineError(errorMessage = "No internet connection")

        val result = error.toSyncError()

        result.shouldBeInstanceOf<SyncError.Retryable.Offline>()
        result.message shouldBe "No internet connection"
    }

    @Test
    fun `should return true given isRetryable on retryable error`() {
        val error: SyncError = SyncError.Retryable.RateLimited()

        error.isRetryable shouldBe true
        error.isPermanent shouldBe false
    }

    @Test
    fun `should return true given isPermanent on permanent error`() {
        val error: SyncError = SyncError.Permanent.AuthenticationFailed()

        error.isPermanent shouldBe true
        error.isRetryable shouldBe false
    }

    @Test
    fun `should return false given isRetryable on unknown error`() {
        val error: SyncError = SyncError.Unknown("Unknown")

        error.isRetryable shouldBe false
        error.isPermanent shouldBe false
    }
}
