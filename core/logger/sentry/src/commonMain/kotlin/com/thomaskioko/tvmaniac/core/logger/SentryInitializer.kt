package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import com.thomaskioko.tvmaniac.core.base.Initializer
import com.thomaskioko.tvmaniac.core.base.Initializers
import com.thomaskioko.tvmaniac.core.base.MainCoroutineScope
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.SentryFlagQualifier
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Inject
public class SentryInitializer(
    @SentryFlagQualifier private val sentryFlag: FeatureFlag<Boolean>,
    private val crashReportingPreference: CrashReportingPreference,
    private val sentryConfig: SentryConfig,
    private val reporter: SentryCrashReporter,
    @MainCoroutineScope private val scope: CoroutineScope,
) {

    public fun init() {
        val hasDsn = sentryConfig.dsn.isNotBlank()
        scope.launch {
            combine(
                sentryFlag.observe(),
                crashReportingPreference.observeCrashReportingEnabled(),
            ) { isFlagOn, isCrashReportingOn ->
                when {
                    !isCrashReportingOn || !hasDsn -> SentryMode.Off
                    isFlagOn -> SentryMode.On
                    else -> SentryMode.Waiting
                }
            }
                .distinctUntilChanged()
                .collect { reporter.setMode(it) }
        }
    }
}

@ContributesTo(AppScope::class)
public interface SentryInitializerModule {
    public companion object {
        @Provides
        @IntoSet
        @Initializers
        public fun provideSentryInitializer(bind: SentryInitializer): Initializer = Initializer { bind.init() }
    }
}
