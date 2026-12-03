package com.thomaskioko.tvmaniac.testing.integration.bindings

import com.thomaskioko.tvmaniac.core.logger.AndroidCrashReporter
import com.thomaskioko.tvmaniac.core.logger.CompositeCrashReporter
import com.thomaskioko.tvmaniac.core.logger.CompositeLogger
import com.thomaskioko.tvmaniac.core.logger.CrashReporter
import com.thomaskioko.tvmaniac.core.logger.FirebaseCrashLogger
import com.thomaskioko.tvmaniac.core.logger.KermitLogger
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.logger.LoggingInitializerModule
import com.thomaskioko.tvmaniac.core.logger.SentryInitializerModule
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeCrashReporter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [
        CompositeLogger::class,
        KermitLogger::class,
        FirebaseCrashLogger::class,
        AndroidCrashReporter::class,
        CompositeCrashReporter::class,
        LoggingInitializerModule::class,
        SentryInitializerModule::class,
    ],
)
public object TestLoggerBindingContainer {

    @Provides
    @SingleIn(AppScope::class)
    public fun provideLogger(): Logger = KermitLogger().apply { setup(debugMode = true) }

    @Provides
    @SingleIn(AppScope::class)
    public fun provideCrashReporter(): CrashReporter = FakeCrashReporter()
}
