package com.thomaskioko.tvmaniac.simkl.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.simkl.api.SimklShowsRemoteDataSource
import com.thomaskioko.tvmaniac.simkl.api.model.SimklSearchShowResponse

public class FakeSimklShowsRemoteDataSource : SimklShowsRemoteDataSource {

    private var searchShowsResponse: ApiResponse<List<SimklSearchShowResponse>> = ApiResponse.Success(emptyList())
    private var simklIdResponse: ApiResponse<Long?> = ApiResponse.Success(null)
    public var lastFindSimklIdTmdbId: Long? = null
        private set

    public fun setSearchShowsResponse(response: ApiResponse<List<SimklSearchShowResponse>>) {
        searchShowsResponse = response
    }

    public fun setSimklIdResponse(response: ApiResponse<Long?>) {
        simklIdResponse = response
    }

    override suspend fun searchShows(query: String, limit: Int): ApiResponse<List<SimklSearchShowResponse>> = searchShowsResponse

    override suspend fun findSimklId(tmdbId: Long): ApiResponse<Long?> {
        lastFindSimklIdTmdbId = tmdbId
        return simklIdResponse
    }
}
