@file:OptIn(ExperimentalCoroutinesApi::class)

package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import com.thomaskioko.tvmaniac.core.logger.FakeSentrySdk.Call
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReportingPreference
import com.thomaskioko.tvmaniac.featureflags.testing.FakeFeatureFlag
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

private class FakeSentryConfig(override val dsn: String) : SentryConfig

class SentryInitializerTest {

    private val sdk = FakeSentrySdk()
    private val reporter = SentryCrashReporter(sdk)
    private val flag = FakeFeatureFlag(initial = true)
    private val preference = FakeCrashReportingPreference()

    @Test
    fun `should start Sentry given the flag and the setting and the DSN all allow it`() = runTest {
        val job = initialize(dsn = "https://key@sentry.io/1")

        sdk.calls shouldBe listOf(Call.Start)
        job.cancel()
    }

    @Test
    fun `should keep Sentry waiting given only the flag is off`() = runTest {
        flag.value = false
        val job = initialize(dsn = "https://key@sentry.io/1")
        reporter.log("queued")

        sdk.calls shouldBe emptyList()
        flag.value = true
        runCurrent()

        sdk.calls shouldBe listOf(Call.Start, Call.AddBreadcrumb("queued"))
        job.cancel()
    }

    @Test
    fun `should turn Sentry off given the setting is off`() = runTest {
        preference.setCrashReportingEnabled(false)
        val job = initialize(dsn = "https://key@sentry.io/1")
        reporter.log("hidden")

        sdk.calls shouldBe emptyList()
        preference.setCrashReportingEnabled(true)
        runCurrent()

        sdk.calls shouldBe listOf(Call.Start)
        job.cancel()
    }

    @Test
    fun `should turn Sentry off given the DSN is blank`() = runTest {
        val job = initialize(dsn = "")
        reporter.log("hidden")

        sdk.calls shouldBe emptyList()
        reporter.setMode(SentryMode.On)

        sdk.calls shouldBe listOf(Call.Start)
        job.cancel()
    }

    @Test
    fun `should close Sentry given the setting turns off while it runs`() = runTest {
        val job = initialize(dsn = "https://key@sentry.io/1")

        preference.setCrashReportingEnabled(false)
        runCurrent()

        sdk.calls shouldBe listOf(Call.Start, Call.Close)
        job.cancel()
    }

    @Test
    fun `should start Sentry once given the same setting twice`() = runTest {
        val repeatedPreference = object : CrashReportingPreference {
            override fun observeCrashReportingEnabled(): Flow<Boolean> = flowOf(true, true)
        }
        val job = initialize(dsn = "https://key@sentry.io/1", crashReportingPreference = repeatedPreference)

        sdk.calls shouldBe listOf(Call.Start)
        job.cancel()
    }

    private fun TestScope.initialize(
        dsn: String,
        crashReportingPreference: CrashReportingPreference = preference,
    ): Job {
        val job = Job()
        SentryInitializer(
            sentryFlag = flag,
            crashReportingPreference = crashReportingPreference,
            sentryConfig = FakeSentryConfig(dsn),
            reporter = reporter,
            scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job),
        ).init()
        runCurrent()
        return job
    }
}
