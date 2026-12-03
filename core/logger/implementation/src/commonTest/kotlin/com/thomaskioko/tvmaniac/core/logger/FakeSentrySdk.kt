package com.thomaskioko.tvmaniac.core.logger

class FakeSentrySdk : SentrySdk {

    private val callList: MutableList<Call> = mutableListOf()

    val calls: List<Call> get() = callList.toList()

    override fun start() {
        callList += Call.Start
    }

    override fun close() {
        callList += Call.Close
    }

    override fun captureException(throwable: Throwable, tags: Map<String, String>) {
        callList += Call.CaptureException(throwable, tags)
    }

    override fun addBreadcrumb(message: String) {
        callList += Call.AddBreadcrumb(message)
    }

    override fun setTag(key: String, value: String) {
        callList += Call.SetTag(key, value)
    }

    sealed interface Call {
        data object Start : Call
        data object Close : Call
        data class CaptureException(val throwable: Throwable, val tags: Map<String, String>) : Call
        data class AddBreadcrumb(val message: String) : Call
        data class SetTag(val key: String, val value: String) : Call
    }
}
