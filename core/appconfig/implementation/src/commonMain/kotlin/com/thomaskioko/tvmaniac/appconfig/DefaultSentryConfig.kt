package com.thomaskioko.tvmaniac.appconfig

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultSentryConfig(
    appMetadata: AppMetadata,
) : SentryConfig {
    override val dsn: String = when (appMetadata.platform) {
        Platform.ANDROID -> BuildConfig.SENTRY_DSN_ANDROID
        Platform.IOS -> BuildConfig.SENTRY_DSN_IOS
    }
}
