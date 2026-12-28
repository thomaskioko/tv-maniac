package com.thomaskioko.tvmaniac.tmdb.api

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse

public interface TmdbPersonNetworkDataSource {

    public suspend fun getPerson(id: Long): ApiResponse<TmdbPersonResponse>
}
