package com.thomaskioko.trakt.service.implementation.api

import com.thomaskioko.tvmaniac.core.base.TraktApi
import com.thomaskioko.tvmaniac.core.networkutil.api.extensions.authSafeRequest
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.trakt.api.TraktUserRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddShowRequest
import com.thomaskioko.tvmaniac.trakt.api.model.TraktFavoriteShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenItemResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenSection
import com.thomaskioko.tvmaniac.trakt.api.model.TraktPersonalListsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktRemoveHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShow
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktUserResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktUserStatsResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.path

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultTraktUserRemoteDataSource(
    @TraktApi
    private val httpClient: HttpClient,
) : TraktUserRemoteDataSource {

    override suspend fun getUser(userId: String): ApiResponse<TraktUserResponse> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Get
                path("users/$userId")
                parameter("extended", "full")
            }
        }

    override suspend fun getUserStats(userId: String): ApiResponse<TraktUserStatsResponse> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Get
                path("users/$userId/stats")
            }
        }

    override suspend fun getUserList(userId: String): List<TraktPersonalListsResponse> =
        httpClient.get("users/$userId/lists").body()

    override suspend fun getFavoriteShows(userId: String): ApiResponse<List<TraktFavoriteShowResponse>> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Get
                path("users/$userId/favorites/shows")
                parameter("extended", "full")
            }
        }

    override suspend fun getHiddenProgressWatched(type: String): ApiResponse<List<TraktHiddenItemResponse>> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Get
                path("users/hidden/progress_watched")
                parameters.append("type", type)
            }
        }

    override suspend fun getHiddenShows(
        section: TraktHiddenSection,
        page: Int,
        limit: Int,
    ): ApiResponse<List<TraktHiddenItemResponse>> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Get
                path("users/hidden/${section.path}")
                parameter("type", "show")
                parameter("page", page)
                parameter("limit", limit)
            }
        }

    override suspend fun addHiddenShows(
        section: TraktHiddenSection,
        shows: List<TraktShowIds>,
    ): ApiResponse<TraktAddHiddenShowsResponse> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Post
                path("users/hidden/${section.path}")
            }
            contentType(ContentType.Application.Json)
            setBody(TraktAddShowRequest(shows = shows.map { TraktShow(ids = it) }))
        }

    override suspend fun removeHiddenShows(
        section: TraktHiddenSection,
        shows: List<TraktShowIds>,
    ): ApiResponse<TraktRemoveHiddenShowsResponse> =
        httpClient.authSafeRequest {
            url {
                method = HttpMethod.Post
                path("users/hidden/${section.path}/remove")
            }
            contentType(ContentType.Application.Json)
            setBody(TraktAddShowRequest(shows = shows.map { TraktShow(ids = it) }))
        }
}
