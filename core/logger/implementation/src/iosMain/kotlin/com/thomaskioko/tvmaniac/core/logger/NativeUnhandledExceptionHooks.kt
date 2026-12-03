package com.thomaskioko.tvmaniac.core.logger

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

@OptIn(ExperimentalNativeApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class NativeUnhandledExceptionHooks : UnhandledExceptionHooks {

    override fun install(hook: (Throwable) -> Unit): ((Throwable) -> Unit)? = setUnhandledExceptionHook(hook)

    override fun terminate(throwable: Throwable): Unit = terminateWithUnhandledException(throwable)
}
