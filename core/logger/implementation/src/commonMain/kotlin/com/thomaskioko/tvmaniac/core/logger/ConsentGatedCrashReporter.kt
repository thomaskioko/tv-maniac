package com.thomaskioko.tvmaniac.core.logger

import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

internal class ConsentGatedCrashReporter(
    private val sdk: CrashlyticsSdk,
) : CrashReporter {

    private val lock = reentrantLock()
    private var collectionEnabled = false

    override fun setCollectionEnabled(enabled: Boolean): Unit = lock.withLock {
        collectionEnabled = enabled
        sdk.setCollectionEnabled(enabled)
        if (!enabled) sdk.deleteUnsentReports()
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>): Unit = lock.withLock {
        if (collectionEnabled) sdk.recordException(throwable, keys)
    }

    override fun setCustomKey(key: String, value: String): Unit = lock.withLock {
        sdk.setCustomKey(key, value)
    }

    override fun setUserId(userId: String): Unit = lock.withLock {
        sdk.setUserId(userId)
    }

    override fun log(message: String): Unit = lock.withLock {
        if (collectionEnabled) sdk.log(message)
    }
}
