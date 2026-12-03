package com.thomaskioko.tvmaniac.core.logger

internal class IosCrashlyticsSdk(
    private val crashlytics: Crashlytics,
    private val configuration: CrashlyticsConfiguration,
) : CrashlyticsSdk {

    private val customKeys: MutableMap<String, String> = mutableMapOf()

    override fun setCollectionEnabled(enabled: Boolean) {
        if (configuration.isConfigured) configuration.setCollectionEnabled(enabled)
    }

    override fun deleteUnsentReports() {
        if (configuration.isConfigured) configuration.deleteUnsentReports()
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        keys.forEach { (key, value) -> crashlytics.setCustomValue(key, value) }
        crashlytics.sendHandledException(throwable)
        keys.keys.forEach { key -> crashlytics.setCustomValue(key, customKeys[key].orEmpty()) }
    }

    override fun log(message: String) {
        crashlytics.logMessage(message)
    }

    override fun setCustomKey(key: String, value: String) {
        customKeys[key] = value
        crashlytics.setCustomValue(key, value)
    }

    override fun setUserId(userId: String) {
        crashlytics.setUserId(userId)
    }
}
