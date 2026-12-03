package com.thomaskioko.tvmaniac.featureflags.flags

import io.github.thomaskioko.codegen.annotations.FeatureFlag

@FeatureFlag(
    key = "enable_sentry",
    title = "Sentry",
    description = "Send crash reports, errors and log lines to Sentry as well as Crashlytics.",
    defaultValue = false,
    dateAdded = "2026-12-03",
)
public object SentryFlag
