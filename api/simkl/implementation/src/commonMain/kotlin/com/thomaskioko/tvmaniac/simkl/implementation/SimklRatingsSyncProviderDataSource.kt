package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.map
import com.thomaskioko.tvmaniac.data.ratings.api.CommunityRating
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRemoteDataSource
import com.thomaskioko.tvmaniac.data.ratings.api.RemoteShowRating
import com.thomaskioko.tvmaniac.simkl.api.SimklRatingsRemoteDataSource
import com.thomaskioko.tvmaniac.simkl.api.SimklShowsRemoteDataSource
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatingIdItem
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatingItem
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatingsRequest
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRemoveRatingsRequest
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
public class SimklRatingsSyncProviderDataSource(
    private val remoteDataSource: SimklRatingsRemoteDataSource,
    private val showsRemoteDataSource: SimklShowsRemoteDataSource,
) : RatingsRemoteDataSource {

    override val provider: SyncProviderSource = SyncProviderSource.SIMKL

    override suspend fun addShowRating(tmdbId: Long, rating: Int): ApiResponse<Unit> =
        remoteDataSource.addRatings(
            SimklRatingsRequest(
                shows = listOf(
                    SimklRatingItem(rating = rating, ids = SimklShowIds(tmdb = tmdbId.toString())),
                ),
            ),
        ).map { }

    override suspend fun removeShowRating(tmdbId: Long): ApiResponse<Unit> =
        remoteDataSource.removeRatings(
            SimklRemoveRatingsRequest(
                shows = listOf(
                    SimklRatingIdItem(ids = SimklShowIds(tmdb = tmdbId.toString())),
                ),
            ),
        ).map { }

    override suspend fun getShowCommunityRating(providerShowId: Long): ApiResponse<CommunityRating> =
        when (val response = remoteDataSource.getShowSummary(providerShowId)) {
            is ApiResponse.Success -> {
                val simklRating = response.body.ratings?.simkl
                val rating = simklRating?.rating
                if (rating != null) {
                    ApiResponse.Success(CommunityRating(rating = rating, votes = (simklRating.votes ?: 0).toLong()))
                } else {
                    ApiResponse.Error.HttpError(
                        code = 404,
                        errorBody = null,
                        errorMessage = "No Simkl community rating for show $providerShowId",
                        service = ApiService.Simkl,
                    )
                }
            }
            is ApiResponse.Unauthenticated -> response
            is ApiResponse.Error.HttpError -> ApiResponse.Error.HttpError(
                code = response.code,
                errorBody = response.errorBody,
                errorMessage = response.errorMessage,
                service = response.service,
            )
            is ApiResponse.Error.SerializationError -> response
            is ApiResponse.Error.NetworkFailure -> response
            is ApiResponse.Error.OfflineError -> response
        }

    override suspend fun getShowUserRating(providerShowId: Long): ApiResponse<Int?> =
        remoteDataSource.getUserShowRatings().map { response ->
            response.shows.firstOrNull { it.show.ids.simkl == providerShowId }?.userRating
        }

    override suspend fun findProviderShowId(tmdbId: Long): ApiResponse<Long?> =
        showsRemoteDataSource.findSimklId(tmdbId)

    override suspend fun getShowUserRatings(): ApiResponse<List<RemoteShowRating>> =
        remoteDataSource.getUserShowRatings().map { response ->
            response.shows.mapNotNull { entry ->
                val tmdbId = entry.show.ids.tmdb?.toLongOrNull()
                val userRating = entry.userRating
                if (tmdbId == null || userRating == null) {
                    null
                } else {
                    RemoteShowRating(tmdbId = tmdbId, userRating = userRating)
                }
            }
        }

    override suspend fun addSeasonRating(seasonTmdbId: Long, rating: Int): ApiResponse<Unit> = unsupportedRating()

    override suspend fun removeSeasonRating(seasonTmdbId: Long): ApiResponse<Unit> = unsupportedRating()

    override suspend fun addEpisodeRating(episodeTmdbId: Long, rating: Int): ApiResponse<Unit> = unsupportedRating()

    override suspend fun removeEpisodeRating(episodeTmdbId: Long): ApiResponse<Unit> = unsupportedRating()

    private fun unsupportedRating(): ApiResponse<Unit> = ApiResponse.Success(Unit)
}
