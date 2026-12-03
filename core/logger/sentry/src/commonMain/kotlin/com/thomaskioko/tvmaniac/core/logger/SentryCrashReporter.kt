package com.thomaskioko.tvmaniac.core.logger

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

private const val MAX_QUEUED_CALLS = 100

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class SentryCrashReporter internal constructor(
    private val sdk: SentrySdk,
) : CrashReporter {

    private val lock = reentrantLock()
    private val customKeys: MutableMap<String, String> = mutableMapOf()
    private val queue: ArrayDeque<QueuedCall> = ArrayDeque()
    private var mode: SentryMode = SentryMode.Waiting

    public fun setMode(newMode: SentryMode): Unit = lock.withLock {
        val wasOn = mode == SentryMode.On
        mode = newMode
        when (newMode) {
            SentryMode.On -> start()
            SentryMode.Waiting -> if (wasOn) sdk.close()
            SentryMode.Off -> {
                queue.clear()
                if (wasOn) sdk.close()
            }
        }
    }

    override fun setCollectionEnabled(enabled: Boolean) {
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>): Unit = lock.withLock {
        when (mode) {
            SentryMode.On -> sdk.captureException(throwable, keys)
            SentryMode.Waiting -> enqueue(QueuedCall.Error(throwable, customKeys + keys))
            SentryMode.Off -> Unit
        }
    }

    override fun setCustomKey(key: String, value: String): Unit = lock.withLock {
        customKeys[key] = value
        if (mode == SentryMode.On) sdk.setTag(key, value)
    }

    override fun setUserId(userId: String) {
    }

    override fun log(message: String): Unit = lock.withLock {
        when (mode) {
            SentryMode.On -> sdk.addBreadcrumb(message)
            SentryMode.Waiting -> enqueue(QueuedCall.Log(message))
            SentryMode.Off -> Unit
        }
    }

    private fun start() {
        sdk.start()
        customKeys.forEach { (key, value) -> sdk.setTag(key, value) }
        while (queue.isNotEmpty()) {
            when (val call = queue.removeFirst()) {
                is QueuedCall.Log -> sdk.addBreadcrumb(call.message)
                is QueuedCall.Error -> sdk.captureException(call.throwable, call.tags)
            }
        }
    }

    private fun enqueue(call: QueuedCall) {
        queue.addLast(call)
        if (queue.size > MAX_QUEUED_CALLS) queue.removeFirst()
    }

    private sealed interface QueuedCall {
        class Log(val message: String) : QueuedCall
        class Error(val throwable: Throwable, val tags: Map<String, String>) : QueuedCall
    }
}
