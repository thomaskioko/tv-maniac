package com.thomaskioko.tvmaniac.startwatching.testing

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.startwatching.api.RemotePlanToWatchShow
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingRemoteDataSource

public class FakeStartWatchingRemoteDataSource(
    override val provider: SyncProviderSource = SyncProviderSource.TRAKT,
    private val planToWatchResponse: ApiResponse<List<RemotePlanToWatchShow>> = ApiResponse.Success(emptyList()),
) : StartWatchingRemoteDataSource {

    private var stepWhileAnswering: suspend () -> Unit = {}

    public fun setStepWhileAnswering(step: suspend () -> Unit) {
        stepWhileAnswering = step
    }

    override suspend fun getPlanToWatch(): ApiResponse<List<RemotePlanToWatchShow>> {
        stepWhileAnswering()
        return planToWatchResponse
    }
}
