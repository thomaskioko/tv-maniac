package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.atomicfu.atomic
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.getStackTraceAddresses

@OptIn(ExperimentalNativeApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class IosSentrySdk internal constructor(
    private val sentryConfig: SentryConfig,
    private val debugConfig: DebugConfig,
    private val bridge: SentryCocoaBridge,
    private val unhandledExceptionHooks: UnhandledExceptionHooks,
) : SentrySdk {

    private val isRunning = atomic(false)
    private val previousHook = atomic<((Throwable) -> Unit)?>(null)
    private var isHookInstalled = false

    override fun start() {
        bridge.start(dsn = sentryConfig.dsn, environment = if (debugConfig.isDebug) "debug" else "release")
        isRunning.value = true
        wrapUnhandledExceptionHook()
    }

    override fun close() {
        isRunning.value = false
        bridge.close()
    }

    override fun captureException(throwable: Throwable, tags: Map<String, String>) {
        send(throwable, tags, isCrash = false)
    }

    override fun addBreadcrumb(message: String) {
        bridge.addBreadcrumb(message)
    }

    override fun setTag(key: String, value: String) {
        bridge.setTag(key, value)
    }

    private fun wrapUnhandledExceptionHook() {
        if (isHookInstalled) return
        isHookInstalled = true
        previousHook.value = unhandledExceptionHooks.install { throwable ->
            if (isRunning.value) send(throwable, emptyMap(), isCrash = true)
            previousHook.value?.invoke(throwable)
            unhandledExceptionHooks.terminate(throwable)
        }
    }

    private fun send(throwable: Throwable, tags: Map<String, String>, isCrash: Boolean) {
        bridge.captureException(
            type = throwable::class.qualifiedName ?: throwable::class.simpleName ?: "Throwable",
            message = throwable.message,
            stackAddresses = throwable.getStackTraceAddresses(),
            tags = tags,
            isCrash = isCrash,
        )
    }
}
