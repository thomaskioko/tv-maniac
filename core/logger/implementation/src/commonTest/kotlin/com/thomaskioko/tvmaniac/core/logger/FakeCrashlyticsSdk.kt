package com.thomaskioko.tvmaniac.core.logger

internal class FakeCrashlyticsSdk : CrashlyticsSdk {

    private val callList: MutableList<Call> = mutableListOf()

    val calls: List<Call> get() = callList.toList()

    override fun setCollectionEnabled(enabled: Boolean) {
        callList += Call.SetCollectionEnabled(enabled)
    }

    override fun deleteUnsentReports() {
        callList += Call.DeleteUnsentReports
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        callList += Call.RecordException(throwable, keys)
    }

    override fun log(message: String) {
        callList += Call.Log(message)
    }

    override fun setCustomKey(key: String, value: String) {
        callList += Call.SetCustomKey(key, value)
    }

    override fun setUserId(userId: String) {
        callList += Call.SetUserId(userId)
    }

    sealed interface Call {
        data class SetCollectionEnabled(val enabled: Boolean) : Call
        data object DeleteUnsentReports : Call
        data class RecordException(val throwable: Throwable, val keys: Map<String, String>) : Call
        data class Log(val message: String) : Call
        data class SetCustomKey(val key: String, val value: String) : Call
        data class SetUserId(val userId: String) : Call
    }
}
