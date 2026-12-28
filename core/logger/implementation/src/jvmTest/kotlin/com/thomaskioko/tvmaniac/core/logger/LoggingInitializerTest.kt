package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.Platform
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReporter
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReportingPreference
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class LoggingInitializerTest {

    private val crashReporter = FakeCrashReporter()
    private val preference = FakeCrashReportingPreference()

    @Test
    fun `should keep collection off given a debug build`() = runTest {
        initialize(isDebug = true, versionName = "0.1.2-debug")

        crashReporter.isCollectionEnabled shouldBe false
        crashReporter.customKeys shouldBe mapOf("build_type" to "debug")
    }

    @Test
    fun `should collect reports with the dev build type given a dev build`() = runTest {
        initialize(isDebug = false, versionName = "0.1.2-dev")

        crashReporter.isCollectionEnabled shouldBe true
        crashReporter.customKeys shouldBe mapOf("build_type" to "dev")
    }

    @Test
    fun `should collect reports with the release build type given a version without a suffix`() = runTest {
        initialize(isDebug = false, versionName = "0.1.2")

        crashReporter.isCollectionEnabled shouldBe true
        crashReporter.customKeys shouldBe mapOf("build_type" to "release")
    }

    @Test
    fun `should keep collection off given crash reporting is off in settings`() = runTest {
        preference.setCrashReportingEnabled(false)

        initialize(isDebug = false, versionName = "0.1.2")

        crashReporter.isCollectionEnabled shouldBe false
    }

    private fun TestScope.initialize(isDebug: Boolean, versionName: String) {
        LoggingInitializer(
            appMetadata = AppMetadata(
                versionName = versionName,
                versionCode = 1,
                packageName = "com.thomaskioko.tvmaniac",
                platform = Platform.ANDROID,
            ),
            debugConfig = object : DebugConfig {
                override val isDebug: Boolean = isDebug
            },
            crashReporter = crashReporter,
            crashReportingPreference = preference,
            logger = FakeLogger(),
            scope = backgroundScope,
        ).init()
        runCurrent()
    }
}
