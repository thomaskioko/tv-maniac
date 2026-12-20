package com.thomaskioko.tvmaniac.syncactivity.testing

import com.thomaskioko.tvmaniac.syncactivity.api.TraktActivityRepository

public class FakeTraktActivityRepository : TraktActivityRepository {

    private val fetchInvocations = mutableListOf<Boolean>()
    private var clearAllInvocationCount = 0

    public fun fetchInvocations(): List<Boolean> = fetchInvocations.toList()

    public fun clearAllInvocationCount(): Int = clearAllInvocationCount

    override suspend fun fetchLatestActivities(forceRefresh: Boolean) {
        fetchInvocations.add(forceRefresh)
    }

    override suspend fun clearAllActivities() {
        clearAllInvocationCount++
        fetchInvocations.clear()
    }
}
