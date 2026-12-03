package com.thomaskioko.tvmaniac.core.logger

public interface UnhandledExceptionHooks {
    public fun install(hook: (Throwable) -> Unit): ((Throwable) -> Unit)?
    public fun terminate(throwable: Throwable)
}
