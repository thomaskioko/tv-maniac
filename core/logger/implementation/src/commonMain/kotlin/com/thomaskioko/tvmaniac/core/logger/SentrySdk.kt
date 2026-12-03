package com.thomaskioko.tvmaniac.core.logger

public interface SentrySdk {
    public fun start()
    public fun close()
    public fun captureException(throwable: Throwable, tags: Map<String, String>)
    public fun addBreadcrumb(message: String)
    public fun setTag(key: String, value: String)
}
