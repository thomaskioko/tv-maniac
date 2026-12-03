package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.core.logger.FakeSentrySdk.Call
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SentryCrashReporterTest {

    private val sdk = FakeSentrySdk()
    private val reporter = SentryCrashReporter(sdk)

    @Test
    fun `should send the error with its keys as tags given Sentry is on`() {
        val throwable = IllegalStateException("boom")
        reporter.setMode(SentryMode.On)

        reporter.recordException(throwable, mapOf(CrashReportKeys.TAG to "Network", CrashReportKeys.STATUS to "500"))

        sdk.calls.last() shouldBe Call.CaptureException(
            throwable,
            mapOf(CrashReportKeys.TAG to "Network", CrashReportKeys.STATUS to "500"),
        )
    }

    @Test
    fun `should add a breadcrumb given a log line and Sentry is on`() {
        reporter.setMode(SentryMode.On)

        reporter.log("navigated to Home")

        sdk.calls.last() shouldBe Call.AddBreadcrumb("navigated to Home")
    }

    @Test
    fun `should set a tag given a custom key and Sentry is on`() {
        reporter.setMode(SentryMode.On)

        reporter.setCustomKey(CrashReportKeys.PROVIDER, "trakt")

        sdk.calls.last() shouldBe Call.SetTag(CrashReportKeys.PROVIDER, "trakt")
    }

    @Test
    fun `should set the stored custom keys again given the mode turns on`() {
        reporter.setCustomKey(CrashReportKeys.PROVIDER, "trakt")
        reporter.setCustomKey(CrashReportKeys.SIGNED_IN, "true")
        reporter.setCustomKey(CrashReportKeys.PROVIDER, "simkl")

        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(
            Call.Start,
            Call.SetTag(CrashReportKeys.PROVIDER, "simkl"),
            Call.SetTag(CrashReportKeys.SIGNED_IN, "true"),
        )
    }

    @Test
    fun `should send the queued error and log line in order given the mode turns on`() {
        val throwable = IllegalStateException("boom")

        reporter.log("first")
        reporter.recordException(throwable, mapOf(CrashReportKeys.TAG to "Network"))
        reporter.log("last")
        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(
            Call.Start,
            Call.AddBreadcrumb("first"),
            Call.CaptureException(throwable, mapOf(CrashReportKeys.TAG to "Network")),
            Call.AddBreadcrumb("last"),
        )
    }

    @Test
    fun `should keep the custom keys of the moment the error was recorded given the mode turns on`() {
        val throwable = IllegalStateException("boom")
        reporter.setCustomKey(CrashReportKeys.CONNECTIVITY, "wifi")
        reporter.recordException(throwable, mapOf(CrashReportKeys.TAG to "Network"))
        reporter.setCustomKey(CrashReportKeys.CONNECTIVITY, "offline")

        reporter.setMode(SentryMode.On)

        sdk.calls.filterIsInstance<Call.CaptureException>() shouldBe listOf(
            Call.CaptureException(
                throwable,
                mapOf(CrashReportKeys.CONNECTIVITY to "wifi", CrashReportKeys.TAG to "Network"),
            ),
        )
    }

    @Test
    fun `should send nothing recorded while Sentry is off given the mode turns on later`() {
        reporter.setMode(SentryMode.Off)

        reporter.log("hidden")
        reporter.recordException(IllegalStateException("hidden"))
        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start)
    }

    @Test
    fun `should discard the queued calls given the mode turns off`() {
        reporter.log("queued")
        reporter.recordException(IllegalStateException("queued"))

        reporter.setMode(SentryMode.Off)
        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start)
    }

    @Test
    fun `should close Sentry given the mode turns off while it runs`() {
        reporter.setMode(SentryMode.On)

        reporter.setMode(SentryMode.Off)

        sdk.calls shouldBe listOf(Call.Start, Call.Close)
    }

    @Test
    fun `should not close Sentry given the mode turns off before it started`() {
        reporter.setMode(SentryMode.Off)

        sdk.calls shouldBe emptyList()
    }

    @Test
    fun `should keep the newest 100 calls given more were recorded while waiting`() {
        repeat(101) { reporter.log("line $it") }

        reporter.setMode(SentryMode.On)

        val breadcrumbs = sdk.calls.filterIsInstance<Call.AddBreadcrumb>()
        breadcrumbs shouldHaveSize 100
        breadcrumbs.first() shouldBe Call.AddBreadcrumb("line 1")
        breadcrumbs.last() shouldBe Call.AddBreadcrumb("line 100")
    }

    @Test
    fun `should close Sentry and queue new calls given the mode changes from on to waiting`() {
        reporter.setMode(SentryMode.On)

        reporter.setMode(SentryMode.Waiting)
        reporter.log("while waiting")

        sdk.calls shouldBe listOf(Call.Start, Call.Close)

        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start, Call.Close, Call.Start, Call.AddBreadcrumb("while waiting"))
    }

    @Test
    fun `should send the queued error before the stored custom keys given the mode turns on`() {
        val queued = IllegalStateException("queued")
        val live = IllegalStateException("live")
        reporter.recordException(queued)
        reporter.setCustomKey(CrashReportKeys.SIGNED_IN, "true")

        reporter.setMode(SentryMode.On)
        reporter.recordException(live)

        sdk.calls shouldBe listOf(
            Call.Start,
            Call.CaptureException(queued, emptyMap()),
            Call.SetTag(CrashReportKeys.SIGNED_IN, "true"),
            Call.CaptureException(live, emptyMap()),
        )
    }

    @Test
    fun `should make no call given collection is switched and Sentry is on`() {
        reporter.setMode(SentryMode.On)

        reporter.setCollectionEnabled(false)
        reporter.setCollectionEnabled(true)
        reporter.log("still on")

        sdk.calls shouldBe listOf(Call.Start, Call.AddBreadcrumb("still on"))
    }

    @Test
    fun `should make no call given collection is switched and Sentry is waiting`() {
        reporter.log("queued")

        reporter.setCollectionEnabled(false)
        reporter.setCollectionEnabled(true)

        sdk.calls shouldBe emptyList()

        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start, Call.AddBreadcrumb("queued"))
    }

    @Test
    fun `should make no call given collection is switched and Sentry is off`() {
        reporter.setMode(SentryMode.Off)

        reporter.setCollectionEnabled(true)
        reporter.setCollectionEnabled(false)
        reporter.log("still off")

        sdk.calls shouldBe emptyList()

        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start)
    }

    @Test
    fun `should make no call given a user id`() {
        reporter.setMode(SentryMode.On)

        reporter.setUserId("user-1")

        sdk.calls shouldBe listOf(Call.Start)
    }
}
