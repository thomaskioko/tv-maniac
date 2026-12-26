package com.thomaskioko.tvmaniac.requestmanager.testing

import com.thomaskioko.tvmaniac.resourcemanager.api.RequestManagerRepository
import com.thomaskioko.tvmaniac.resourcemanager.api.RequestTypeConfig
import kotlin.time.Duration
import kotlin.time.Instant

public class FakeRequestManagerRepository(
    initialRequestValid: Boolean = true,
    private val isRecordingRequests: Boolean = false,
) : RequestManagerRepository {
    public var requestValid: Boolean = initialRequestValid
    public var requestExpired: Boolean = !initialRequestValid
    public var upsertCalled: Boolean = false
    private val recordedRequests = mutableMapOf<Pair<Long, String>, Duration>()

    public fun setRequestAge(entityId: Long, requestType: String, age: Duration) {
        recordedRequests[entityId to requestType] = age
    }

    override fun upsert(entityId: Long, requestType: String) {
        upsertCalled = true
        recordedRequests[entityId to requestType] = Duration.ZERO
    }

    override fun upsert(entityId: Long, requestType: String, timestamp: Instant) {
        upsertCalled = true
        recordedRequests[entityId to requestType] = Duration.ZERO
    }

    override fun isRequestExpired(
        entityId: Long,
        requestType: String,
        threshold: Duration,
    ): Boolean =
        if (isRecordingRequests) {
            recordedRequests[entityId to requestType]?.let { age -> age > threshold } ?: true
        } else {
            requestExpired
        }

    override fun isRequestValid(requestType: String, threshold: Duration): Boolean =
        if (isRecordingRequests) {
            !isRequestExpired(RequestTypeConfig.valueOf(requestType).requestId, requestType, threshold)
        } else {
            requestValid
        }

    override fun delete(entityId: Long, requestType: String) {
        recordedRequests.remove(entityId to requestType)
    }

    override fun deleteByType(requestType: String) {
        recordedRequests.keys.removeAll { (_, type) -> type == requestType }
    }

    override fun deleteAll() {
        recordedRequests.clear()
    }

    override fun clearSyncRelatedRequests() {
    }
}
