package com.thomaskioko.tvmaniac.data.ratings.api

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProvider
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse

public interface RatingsRemoteDataSource : SyncProvider {
    public suspend fun addShowRating(tmdbId: Long, rating: Int): ApiResponse<Unit>
    public suspend fun removeShowRating(tmdbId: Long): ApiResponse<Unit>
    public suspend fun getShowCommunityRating(providerShowId: Long): ApiResponse<CommunityRating>
    public suspend fun getShowUserRating(providerShowId: Long): ApiResponse<Int?>
    public suspend fun findProviderShowId(tmdbId: Long): ApiResponse<Long?> = ApiResponse.Success(null)
    public suspend fun getShowUserRatings(): ApiResponse<List<RemoteShowRating>>
    public suspend fun addSeasonRating(seasonTmdbId: Long, rating: Int): ApiResponse<Unit>
    public suspend fun removeSeasonRating(seasonTmdbId: Long): ApiResponse<Unit>
    public suspend fun addEpisodeRating(episodeTmdbId: Long, rating: Int): ApiResponse<Unit>
    public suspend fun removeEpisodeRating(episodeTmdbId: Long): ApiResponse<Unit>
}
