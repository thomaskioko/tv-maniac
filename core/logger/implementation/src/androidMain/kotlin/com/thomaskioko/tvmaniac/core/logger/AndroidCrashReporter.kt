package com.thomaskioko.tvmaniac.core.logger

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class AndroidCrashReporter(
    private val crashlytics: FirebaseCrashlytics?,
) : CrashReporter {

    @Volatile
    private var collectionEnabled = false

    override fun setCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
        crashlytics?.isCrashlyticsCollectionEnabled = enabled
        if (!enabled) crashlytics?.deleteUnsentReports()
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        if (!collectionEnabled) return
        if (keys.isEmpty()) {
            crashlytics?.recordException(throwable)
        } else {
            val customKeysAndValues = CustomKeysAndValues.Builder()
                .apply { keys.forEach { (key, value) -> putString(key, value) } }
                .build()
            crashlytics?.recordException(throwable, customKeysAndValues)
        }
    }

    override fun setCustomKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }

    override fun setUserId(userId: String) {
        crashlytics?.setUserId(userId)
    }

    override fun log(message: String) {
        if (collectionEnabled) crashlytics?.log(message)
    }
}
