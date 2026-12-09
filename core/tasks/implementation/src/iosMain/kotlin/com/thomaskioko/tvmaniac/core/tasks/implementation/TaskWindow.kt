package com.thomaskioko.tvmaniac.core.tasks.implementation

import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class TaskWindow(
    private val submitIfActive: (Double) -> Unit,
    private val complete: (Boolean) -> Unit,
) {
    private val lock = reentrantLock()
    private var isFinished = false
    private var workerJob: Job? = null

    internal fun launchIn(scope: CoroutineScope, block: suspend () -> Unit) {
        val job = scope.launch(start = CoroutineStart.LAZY) { block() }
        val isOpen = lock.withLock {
            if (!isFinished) workerJob = job
            !isFinished
        }
        if (isOpen) job.start() else job.cancel()
    }

    internal fun hasFinished(): Boolean = lock.withLock { isFinished }

    internal fun submitFullInterval(delaySeconds: Double) {
        lock.withLock { if (!isFinished) submitIfActive(delaySeconds) }
    }

    internal fun finish(success: Boolean, retryDelaySeconds: Double?) {
        lock.withLock {
            if (isFinished) return
            isFinished = true
            retryDelaySeconds?.let(submitIfActive)
            complete(success)
        }
    }

    internal fun expire() {
        finish(success = false, retryDelaySeconds = INITIAL_DELAY_SECONDS)
        lock.withLock { workerJob }?.cancel()
    }
}
