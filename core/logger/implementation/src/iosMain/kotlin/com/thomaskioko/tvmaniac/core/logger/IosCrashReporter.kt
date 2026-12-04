package com.thomaskioko.tvmaniac.core.logger

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class IosCrashReporter internal constructor(
    crashlytics: Crashlytics,
    configuration: CrashlyticsConfiguration,
) : CrashReporter by ConsentGatedCrashReporter(IosCrashlyticsSdk(crashlytics, configuration))
