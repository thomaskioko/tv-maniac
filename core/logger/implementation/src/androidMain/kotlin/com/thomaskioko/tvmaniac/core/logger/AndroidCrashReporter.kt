package com.thomaskioko.tvmaniac.core.logger

import com.google.firebase.crashlytics.FirebaseCrashlytics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class AndroidCrashReporter(
    crashlytics: FirebaseCrashlytics?,
) : CrashReporter by ConsentGatedCrashReporter(AndroidCrashlyticsSdk(crashlytics))
