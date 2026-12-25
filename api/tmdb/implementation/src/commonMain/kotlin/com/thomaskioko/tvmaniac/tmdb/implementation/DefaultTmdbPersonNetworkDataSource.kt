package com.thomaskioko.tvmaniac.tmdb.implementation

import com.thomaskioko.tvmaniac.core.base.TmdbApi
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.safeRequest
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.tmdb.api.TmdbPersonNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbPersonResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.parameter
import io.ktor.http.HttpMethod
import io.ktor.http.path

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultTmdbPersonNetworkDataSource(
    @TmdbApi
    private val httpClient: HttpClient,
) : TmdbPersonNetworkDataSource {

    override suspend fun getPerson(id: Long): ApiResponse<TmdbPersonResponse> {
        return httpClient.safeRequest {
            url {
                method = HttpMethod.Get
                path("3/person/$id")
                parameter("append_to_response", "tv_credits")
            }
        }
    }
}
