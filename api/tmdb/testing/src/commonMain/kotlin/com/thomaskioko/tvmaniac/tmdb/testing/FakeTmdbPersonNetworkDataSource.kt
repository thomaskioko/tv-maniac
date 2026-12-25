package com.thomaskioko.tvmaniac.tmdb.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.tmdb.api.TmdbPersonNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse

public class FakeTmdbPersonNetworkDataSource : TmdbPersonNetworkDataSource {

    private var personResponse: ApiResponse<TmdbPersonResponse> =
        ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "FakeTmdbPersonNetworkDataSource: getPerson not configured")

    public fun setPerson(response: ApiResponse<TmdbPersonResponse>) {
        personResponse = response
    }

    override suspend fun getPerson(id: Long): ApiResponse<TmdbPersonResponse> = personResponse
}
