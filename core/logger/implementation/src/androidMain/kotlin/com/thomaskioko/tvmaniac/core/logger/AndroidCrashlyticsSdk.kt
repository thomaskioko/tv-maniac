package com.thomaskioko.tvmaniac.core.logger

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics

internal class AndroidCrashlyticsSdk(
    private val crashlytics: FirebaseCrashlytics?,
) : CrashlyticsSdk {

    override fun setCollectionEnabled(enabled: Boolean) {
        crashlytics?.isCrashlyticsCollectionEnabled = enabled
    }

    override fun deleteUnsentReports() {
        crashlytics?.deleteUnsentReports()
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        if (keys.isEmpty()) {
            crashlytics?.recordException(throwable)
        } else {
            val customKeysAndValues = CustomKeysAndValues.Builder()
                .apply { keys.forEach { (key, value) -> putString(key, value) } }
                .build()
            crashlytics?.recordException(throwable, customKeysAndValues)
        }
    }

    override fun log(message: String) {
        crashlytics?.log(message)
    }

    override fun setCustomKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }

    override fun setUserId(userId: String) {
        crashlytics?.setUserId(userId)
    }
}
