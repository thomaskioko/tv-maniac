package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReporter
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test

class FirebaseCrashLoggerTest {

    private val crashReporter = FakeCrashReporter()
    private val firebaseCrashLogger = FirebaseCrashLogger(crashReporter)

    @Test
    fun `should record exception once with keys and tag given error with throwable`() {
        val throwable = IllegalStateException("boom")

        firebaseCrashLogger.error(
            tag = "Network",
            message = "Request failed",
            throwable = throwable,
            keys = mapOf("endpoint" to "/shows/{id}", "status" to "500"),
        )

        crashReporter.recordedExceptions shouldHaveSize 1
        val recorded = crashReporter.recordedExceptions.first()
        recorded.throwable shouldBe throwable
        recorded.keys shouldBe mapOf("endpoint" to "/shows/{id}", "status" to "500", "tag" to "Network")
        crashReporter.breadcrumbs shouldBe listOf("[Network] Request failed (endpoint=/shows/{id}, status=500)")
    }

    @Test
    fun `should write the message as a breadcrumb given an error without a tag`() {
        val throwable = IllegalStateException("boom")

        firebaseCrashLogger.error(message = "Error while fetching", throwable = throwable)

        crashReporter.recordedExceptions.map { it.throwable } shouldBe listOf(throwable)
        crashReporter.breadcrumbs shouldBe listOf("Error while fetching")
    }

    @Test
    fun `should leave empty keys out of the breadcrumb given a key without a value`() {
        firebaseCrashLogger.error(
            tag = "Network",
            message = "Request failed",
            throwable = IllegalStateException("boom"),
            keys = mapOf("endpoint" to "/shows/{id}", "status" to ""),
        )

        crashReporter.breadcrumbs shouldBe listOf("[Network] Request failed (endpoint=/shows/{id})")
    }

    @Test
    fun `should write breadcrumb only given an error that the API client already reported`() {
        firebaseCrashLogger.error(tag = "Sync", message = "Sync [library] failed", throwable = ApiFailure(isReported = true))
        firebaseCrashLogger.error(message = "Error while fetching", throwable = ApiFailure(isReported = true))

        crashReporter.recordedExceptions.shouldBeEmpty()
        crashReporter.breadcrumbs shouldBe listOf(
            "[Sync] Sync [library] failed: ApiFailure: TMDB HTTP 404",
            "Error while fetching: ApiFailure: TMDB HTTP 404",
        )
    }

    @Test
    fun `should write breadcrumb only given an error caused by a reported failure`() {
        val wrapped = IllegalStateException("wrapped", ApiFailure(isReported = true))

        firebaseCrashLogger.error(tag = "Sync", message = "Sync failed", throwable = wrapped)

        crashReporter.recordedExceptions.shouldBeEmpty()
    }

    @Test
    fun `should record the exception given a failure that is not reported yet`() {
        val rejected = ApiFailure(isReported = false)

        firebaseCrashLogger.error(tag = "Sync", message = "Sync failed", throwable = rejected)

        crashReporter.recordedExceptions.map { it.throwable } shouldBe listOf(rejected)
    }

    private class ApiFailure(override val isReported: Boolean) : Exception("TMDB HTTP 404"), ReportedFailure

    @Test
    fun `should write breadcrumb only given warning with throwable`() {
        val throwable = IllegalStateException("timeout")

        firebaseCrashLogger.warning(tag = "Network", message = "Request timed out", throwable = throwable)

        crashReporter.recordedExceptions.shouldBeEmpty()
        crashReporter.breadcrumbs shouldHaveSize 1
        crashReporter.breadcrumbs.first() shouldBe "[Network] Request timed out: IllegalStateException: timeout"
    }

    @Test
    fun `should write breadcrumb with repeat and skip report given duplicate failure`() {
        val throwable = IllegalStateException("boom")
        val keys = mapOf("endpoint" to "/shows/{id}", "status" to "500")

        firebaseCrashLogger.error(tag = "Network", message = "Request failed", throwable = throwable, keys = keys)
        firebaseCrashLogger.error(tag = "Network", message = "Request failed", throwable = throwable, keys = keys)

        crashReporter.recordedExceptions shouldHaveSize 1
        crashReporter.breadcrumbs shouldHaveSize 2
        crashReporter.breadcrumbs.last() shouldContain "repeat=true"
    }

    @Test
    fun `should record both exceptions given the same failure of two sync steps`() {
        val rejected = ApiFailure(isReported = false)

        firebaseCrashLogger.error(tag = "Sync", message = "Failed", throwable = rejected, keys = mapOf("sync" to "follow"))
        firebaseCrashLogger.error(tag = "Sync", message = "Failed", throwable = rejected, keys = mapOf("sync" to "lists"))

        crashReporter.recordedExceptions.map { it.keys["sync"] } shouldBe listOf("follow", "lists")
    }

    @Test
    fun `should write breadcrumb given two argument error`() {
        firebaseCrashLogger.error(tag = "Network", message = "Request failed")

        crashReporter.recordedExceptions.shouldBeEmpty()
        crashReporter.breadcrumbs shouldBe listOf("[Network] Request failed")
    }
}
