package com.thomaskioko.tvmaniac.core.logger

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.getUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

@OptIn(ExperimentalNativeApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class NativeUnhandledExceptionHooks : UnhandledExceptionHooks {

    override fun current(): ((Throwable) -> Unit)? = getUnhandledExceptionHook()

    override fun install(hook: (Throwable) -> Unit) {
        setUnhandledExceptionHook(hook)
    }

    override fun terminate(throwable: Throwable): Unit = terminateWithUnhandledException(throwable)
}
