package com.thomaskioko.tvmaniac.trakt.api

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktLastActivitiesResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktPlaybackEpisodeResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktUpNextNitroResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedShowResponse

public interface TraktSyncRemoteDataSource {

    public suspend fun getLastActivities(): ApiResponse<TraktLastActivitiesResponse>

    public suspend fun getPlaybackEpisodes(
        limit: Int = 100,
    ): ApiResponse<List<TraktPlaybackEpisodeResponse>>

    public suspend fun getShowWatchedProgress(
        showId: Long,
        lastActivity: String? = null,
        hidden: Boolean = false,
        specials: Boolean = false,
    ): ApiResponse<TraktWatchedProgressResponse>

    public suspend fun getUpNextNitro(
        intent: String = "all",
        limit: Int = 100,
        page: Int = 1,
    ): ApiResponse<List<TraktUpNextNitroResponse>>

    public suspend fun getWatchedShows(
        page: Int = 1,
        limit: Int = 100,
        extended: String = "noseasons",
    ): ApiResponse<List<TraktWatchedShowResponse>>
}
