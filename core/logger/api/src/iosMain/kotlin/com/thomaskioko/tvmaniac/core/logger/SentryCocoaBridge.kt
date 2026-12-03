package com.thomaskioko.tvmaniac.core.logger

public interface SentryCocoaBridge {
    public fun start(dsn: String, environment: String)
    public fun close()
    public fun captureException(
        type: String,
        message: String?,
        stackAddresses: List<Long>,
        tags: Map<String, String>,
        isCrash: Boolean,
    )
    public fun addBreadcrumb(message: String)
    public fun setTag(key: String, value: String)
}
