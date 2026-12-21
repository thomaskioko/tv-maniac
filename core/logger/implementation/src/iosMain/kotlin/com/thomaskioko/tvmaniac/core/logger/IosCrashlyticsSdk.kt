package com.thomaskioko.tvmaniac.core.logger

internal class IosCrashlyticsSdk(
    private val crashlytics: Crashlytics,
    private val configuration: CrashlyticsConfiguration,
) : CrashlyticsSdk {

    override fun setCollectionEnabled(enabled: Boolean) {
        if (configuration.isConfigured) configuration.setCollectionEnabled(enabled)
    }

    override fun deleteUnsentReports() {
        if (configuration.isConfigured) configuration.deleteUnsentReports()
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        crashlytics.sendHandledException(throwable)
    }

    override fun log(message: String) {
        crashlytics.logMessage(message)
    }

    override fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomValue(key, value)
    }

    override fun setUserId(userId: String) {
        crashlytics.setUserId(userId)
    }
}
