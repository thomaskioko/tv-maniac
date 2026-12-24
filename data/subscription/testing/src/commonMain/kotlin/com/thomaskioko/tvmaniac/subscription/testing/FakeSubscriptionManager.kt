package com.thomaskioko.tvmaniac.subscription.testing

import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull

public class FakeSubscriptionManager : SubscriptionManager {

    private val _status = MutableStateFlow(SubscriptionStatus.Free)
    private val _access = MutableStateFlow(SubscriptionFeature.entries.associateWith<SubscriptionFeature, Boolean?> { true })

    public fun setStatus(status: SubscriptionStatus) {
        _status.value = status
    }

    public fun setAccess(feature: SubscriptionFeature, hasAccess: Boolean) {
        _access.value = _access.value + (feature to hasAccess)
    }

    public fun setAccessUnknown(feature: SubscriptionFeature) {
        _access.value = _access.value + (feature to null)
    }

    override fun observeAccess(feature: SubscriptionFeature): Flow<Boolean> = _access.mapNotNull { it.getValue(feature) }

    override suspend fun hasAccess(feature: SubscriptionFeature): Boolean = observeAccess(feature).first()

    override fun observeSubscriptionStatus(): Flow<SubscriptionStatus> = _status
}
