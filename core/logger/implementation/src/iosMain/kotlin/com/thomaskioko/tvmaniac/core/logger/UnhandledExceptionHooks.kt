package com.thomaskioko.tvmaniac.core.logger

public interface UnhandledExceptionHooks {
    public fun current(): ((Throwable) -> Unit)?
    public fun install(hook: (Throwable) -> Unit)
    public fun terminate(throwable: Throwable)
}
