package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.FakeCrashlyticsSdk.Call
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ConsentGatedCrashReporterTest {

    private val sdk = FakeCrashlyticsSdk()
    private val reporter = ConsentGatedCrashReporter(sdk)
    private val throwable = IllegalStateException("boom")

    @Test
    fun `should record the exception with its keys given crash reporting is on`() {
        reporter.setCollectionEnabled(true)

        reporter.recordException(throwable, mapOf(CrashReportKeys.TAG to "Network"))

        sdk.calls.last() shouldBe Call.RecordException(throwable, mapOf(CrashReportKeys.TAG to "Network"))
    }

    @Test
    fun `should write a breadcrumb given crash reporting is on`() {
        reporter.setCollectionEnabled(true)

        reporter.log("navigated to Home")

        sdk.calls.last() shouldBe Call.Log("navigated to Home")
    }

    @Test
    fun `should record no exception given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.recordException(throwable, mapOf(CrashReportKeys.TAG to "Network"))

        sdk.calls.filterIsInstance<Call.RecordException>().shouldBeEmpty()
    }

    @Test
    fun `should write no breadcrumb given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.log("navigated to Home")

        sdk.calls.filterIsInstance<Call.Log>().shouldBeEmpty()
    }

    @Test
    fun `should record nothing given the crash reporting setting is not known yet`() {
        reporter.recordException(throwable, emptyMap())
        reporter.log("navigated to Home")

        sdk.calls.shouldBeEmpty()
    }

    @Test
    fun `should record exceptions and breadcrumbs again given crash reporting is turned back on`() {
        reporter.setCollectionEnabled(false)
        reporter.setCollectionEnabled(true)

        reporter.recordException(throwable, emptyMap())
        reporter.log("navigated to Home")

        sdk.calls.takeLast(2) shouldBe listOf(Call.RecordException(throwable, emptyMap()), Call.Log("navigated to Home"))
    }

    @Test
    fun `should delete unsent reports after turning collection off given crash reporting is turned off`() {
        reporter.setCollectionEnabled(false)

        sdk.calls shouldBe listOf(Call.SetCollectionEnabled(false), Call.DeleteUnsentReports)
    }

    @Test
    fun `should keep unsent reports given crash reporting is turned on`() {
        reporter.setCollectionEnabled(true)

        sdk.calls shouldBe listOf(Call.SetCollectionEnabled(true))
    }

    @Test
    fun `should keep setting custom keys and the user id given crash reporting is off`() {
        reporter.setCollectionEnabled(false)

        reporter.setCustomKey("provider", "trakt")
        reporter.setUserId("user-1")

        sdk.calls.takeLast(2) shouldBe listOf(Call.SetCustomKey("provider", "trakt"), Call.SetUserId("user-1"))
    }
}
