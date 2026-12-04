package com.thomaskioko.tvmaniac.core.logger

internal interface CrashlyticsSdk {
    public fun setCollectionEnabled(enabled: Boolean)
    public fun deleteUnsentReports()
    public fun recordException(throwable: Throwable, keys: Map<String, String>)
    public fun log(message: String)
    public fun setCustomKey(key: String, value: String)
    public fun setUserId(userId: String)
}
