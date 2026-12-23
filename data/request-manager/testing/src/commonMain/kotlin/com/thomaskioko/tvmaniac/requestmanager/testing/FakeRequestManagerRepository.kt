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
    private val recordedRequests = mutableSetOf<Pair<Long, String>>()

    override fun upsert(entityId: Long, requestType: String) {
        upsertCalled = true
        recordedRequests += entityId to requestType
    }

    override fun upsert(entityId: Long, requestType: String, timestamp: Instant) {
        upsertCalled = true
        recordedRequests += entityId to requestType
    }

    override fun isRequestExpired(
        entityId: Long,
        requestType: String,
        threshold: Duration,
    ): Boolean = if (isRecordingRequests) entityId to requestType !in recordedRequests else requestExpired

    override fun isRequestValid(requestType: String, threshold: Duration): Boolean =
        if (isRecordingRequests) {
            !isRequestExpired(RequestTypeConfig.valueOf(requestType).requestId, requestType, threshold)
        } else {
            requestValid
        }

    override fun delete(entityId: Long, requestType: String) {
        recordedRequests -= entityId to requestType
    }

    override fun deleteByType(requestType: String) {
        recordedRequests.removeAll { (_, type) -> type == requestType }
    }

    override fun deleteAll() {
        recordedRequests.clear()
    }

    override fun clearSyncRelatedRequests() {
    }
}
