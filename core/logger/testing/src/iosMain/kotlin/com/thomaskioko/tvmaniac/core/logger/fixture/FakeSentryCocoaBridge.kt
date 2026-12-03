package com.thomaskioko.tvmaniac.core.logger.fixture

import com.thomaskioko.tvmaniac.core.logger.SentryCocoaBridge

public class FakeSentryCocoaBridge : SentryCocoaBridge {

    private val callList: MutableList<Call> = mutableListOf()

    public val calls: List<Call> get() = callList.toList()

    override fun start(dsn: String, environment: String) {
        callList += Call.Start(dsn = dsn, environment = environment)
    }

    override fun close() {
        callList += Call.Close
    }

    override fun captureException(
        type: String,
        message: String?,
        stackAddresses: List<Long>,
        tags: Map<String, String>,
        isCrash: Boolean,
    ) {
        callList += Call.CaptureException(
            type = type,
            message = message,
            stackAddresses = stackAddresses,
            tags = tags,
            isCrash = isCrash,
        )
    }

    override fun addBreadcrumb(message: String) {
        callList += Call.AddBreadcrumb(message)
    }

    override fun setTag(key: String, value: String) {
        callList += Call.SetTag(key, value)
    }

    public sealed interface Call {
        public data class Start(val dsn: String, val environment: String) : Call
        public data object Close : Call
        public data class CaptureException(
            val type: String,
            val message: String?,
            val stackAddresses: List<Long>,
            val tags: Map<String, String>,
            val isCrash: Boolean,
        ) : Call
        public data class AddBreadcrumb(val message: String) : Call
        public data class SetTag(val key: String, val value: String) : Call
    }
}
