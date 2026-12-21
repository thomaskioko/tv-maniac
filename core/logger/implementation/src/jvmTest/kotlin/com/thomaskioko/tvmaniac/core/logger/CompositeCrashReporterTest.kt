package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReporter
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.Test

class CompositeCrashReporterTest {

    private val first = FakeCrashReporter()
    private val second = FakeCrashReporter()
    private val reporter = CompositeCrashReporter(setOf(first, second))

    @Test
    fun `should forward the collection toggle to every reporter given a toggle`() {
        reporter.setCollectionEnabled(false)

        first.isCollectionEnabled shouldBe false
        second.isCollectionEnabled shouldBe false
    }

    @Test
    fun `should forward the exception and keys to every reporter given a report`() {
        val throwable = IllegalStateException("boom")
        val keys = mapOf(CrashReportKeys.TAG to "Network")

        reporter.recordException(throwable, keys)

        listOf(first, second).forEach {
            it.recordedExceptions.map { recorded -> recorded.throwable } shouldBe listOf(throwable)
            it.recordedExceptions.map { recorded -> recorded.keys } shouldBe listOf(keys)
        }
    }

    @Test
    fun `should forward empty keys to every reporter given a report without keys`() {
        val throwable = IllegalStateException("boom")

        reporter.recordException(throwable)

        listOf(first, second).forEach {
            it.recordedExceptions.map { recorded -> recorded.keys } shouldBe listOf(emptyMap())
        }
    }

    @Test
    fun `should forward the custom key to every reporter given a custom key`() {
        reporter.setCustomKey("provider", "trakt")

        first.customKeys shouldBe mapOf("provider" to "trakt")
        second.customKeys shouldBe mapOf("provider" to "trakt")
    }

    @Test
    fun `should forward the user id to every reporter given a user id`() {
        reporter.setUserId("user-1")

        first.userId shouldBe "user-1"
        second.userId shouldBe "user-1"
    }

    @Test
    fun `should forward the breadcrumb to every reporter given a log message`() {
        reporter.log("navigated to Home")

        first.breadcrumbs shouldBe listOf("navigated to Home")
        second.breadcrumbs shouldBe listOf("navigated to Home")
    }

    @Test
    fun `should remove the query string from a breadcrumb given a message with a URL`() {
        reporter.log("Timed out [url=https://api.themoviedb.org/3/tv/1?append_to_response=credits,videos&api_key=secret, timeout=60000] ms")

        first.breadcrumbs shouldBe listOf("Timed out [url=https://api.themoviedb.org/3/tv/1 timeout=60000] ms")
    }

    @Test
    fun `should report no query string given an exception whose cause holds a URL`() {
        val cause = IllegalArgumentException("url=https://api.trakt.tv/users/me?access_token=secret")

        reporter.recordException(IllegalStateException("api_key=secret", cause), mapOf("endpoint" to "/tv?api_key=secret"))

        listOf(first, second).forEach {
            val recorded = it.recordedExceptions.single()
            recorded.throwable.message shouldBe
                "IllegalStateException: , caused by IllegalArgumentException: url=https://api.trakt.tv/users/me"
            recorded.throwable.cause shouldBe null
            recorded.keys shouldBe mapOf("endpoint" to "/tv")
        }
    }

    @Test
    fun `should remove a query string without a value given a message with a URL`() {
        reporter.log("Failed https://example.test/show?preview now")

        first.breadcrumbs shouldBe listOf("Failed https://example.test/show now")
    }

    @Test
    fun `should report no key given a long chain of causes`() {
        val deepest: Throwable = IllegalStateException("API_KEY=secret")
        val outermost = (1..25).fold(deepest) { cause, index -> IllegalStateException("level $index", cause) }

        reporter.recordException(outermost)

        val recorded = first.recordedExceptions.single().throwable
        generateSequence(recorded) { it.cause }.forEach { it.message.orEmpty() shouldNotContain "secret" }
    }

    @Test
    fun `should record the exception given two causes that point to each other`() {
        val inner = IllegalStateException("inner")
        val outer = IllegalStateException("outer", inner)
        inner.initCause(outer)

        reporter.recordException(outer)

        first.recordedExceptions.single().throwable shouldBe outer
    }

    @Test
    fun `should keep a message with a question mark given it holds no query string`() {
        reporter.log("What failed? retry=true WHERE id = ?")

        first.breadcrumbs shouldBe listOf("What failed? retry=true WHERE id = ?")
    }
}
