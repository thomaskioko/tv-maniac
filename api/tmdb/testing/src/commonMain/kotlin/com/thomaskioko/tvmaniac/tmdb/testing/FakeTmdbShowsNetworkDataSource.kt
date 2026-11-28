package com.thomaskioko.tvmaniac.tmdb.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.tmdb.api.TmdbShowsNetworkDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbGenreResult
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowResult

public class FakeTmdbShowsNetworkDataSource(
    private var findShowByExternalIdResponse: ApiResponse<Long?> = ApiResponse.Success(null),
    private var showCreditsResponse: ApiResponse<CreditsResponse> =
        ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "FakeTmdbShowsNetworkDataSource: getShowCredits not configured"),
) : TmdbShowsNetworkDataSource {

    private val findShowByExternalIdResponses = mutableMapOf<String, ApiResponse<Long?>>()

    public fun setFindShowByExternalId(response: ApiResponse<Long?>) {
        findShowByExternalIdResponse = response
    }

    public fun setFindShowByExternalId(externalId: String, response: ApiResponse<Long?>) {
        findShowByExternalIdResponses[externalId] = response
    }

    public fun setShowCredits(response: ApiResponse<CreditsResponse>) {
        showCreditsResponse = response
    }

    override suspend fun getAiringToday(page: Long): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getAiringToday not configured")

    override suspend fun discoverShows(
        page: Long,
        sortBy: String,
        genres: String?,
        watchProviders: String?,
        screenedTheatrically: Boolean,
        voteAverageGte: Double?,
        voteCountGte: Int?,
        firstAirDateGte: String?,
        firstAirDateLte: String?,
    ): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: discoverShows not configured")

    override suspend fun getPopularShows(page: Long): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getPopularShows not configured")

    override suspend fun getTopRatedShows(page: Long): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getTopRatedShows not configured")

    override suspend fun getTrendingShows(timeWindow: String): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getTrendingShows not configured")

    override suspend fun getUpComingShows(
        year: Int,
        page: Long,
        sortBy: String,
    ): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getUpComingShows not configured")

    override suspend fun getUpComingShows(
        page: Long,
        firstAirDate: String,
        lastAirDate: String,
        sortBy: String,
    ): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: getUpComingShows not configured")

    override suspend fun searchShows(query: String): ApiResponse<TmdbShowResult> =
        error("FakeTmdbShowsNetworkDataSource: searchShows not configured")

    override suspend fun getShowGenres(): ApiResponse<TmdbGenreResult> =
        error("FakeTmdbShowsNetworkDataSource: getShowGenres not configured")

    override suspend fun getShowCredits(tmdbId: Long): ApiResponse<CreditsResponse> =
        showCreditsResponse

    override suspend fun findShowByExternalId(
        externalId: String,
        source: String,
    ): ApiResponse<Long?> = findShowByExternalIdResponses[externalId] ?: findShowByExternalIdResponse
}
