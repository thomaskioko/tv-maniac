package com.thomaskioko.tvmaniac.core.logger

internal interface CrashlyticsSdk {
    fun setCollectionEnabled(enabled: Boolean)
    fun deleteUnsentReports()
    fun recordException(throwable: Throwable, keys: Map<String, String>)
    fun log(message: String)
    fun setCustomKey(key: String, value: String)
    fun setUserId(userId: String)
}
