package com.thomaskioko.tvmaniac.trakt.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.trakt.api.TimePeriod
import com.thomaskioko.tvmaniac.trakt.api.TraktShowsRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktGenreResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktSearchResult
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowPeopleResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktVideosResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedProgressResponse

public class FakeTraktShowsRemoteDataSource : TraktShowsRemoteDataSource {
    private val relatedShows = mutableMapOf<Long, List<TraktShowResponse>>()
    private val searchResults = mutableMapOf<Long, ApiResponse<List<TraktSearchResult>>>()

    public fun setRelatedShows(traktId: Long, shows: List<TraktShowResponse>) {
        relatedShows[traktId] = shows
    }

    public fun setSearchResults(tmdbId: Long, results: List<TraktSearchResult>) {
        searchResults[tmdbId] = ApiResponse.Success(results)
    }

    public fun setSearchError(tmdbId: Long, error: ApiResponse.Error<Nothing>) {
        searchResults[tmdbId] = error
    }

    override suspend fun getRelatedShows(showId: Long, page: Int, limit: Int): ApiResponse<List<TraktShowResponse>> =
        ApiResponse.Success(relatedShows[showId] ?: error("No related shows set for Trakt id $showId"))

    override suspend fun getTrendingShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowsResponse>> = notConfigured()
    override suspend fun getGenres(): ApiResponse<List<TraktGenreResponse>> = notConfigured()
    override suspend fun getPopularShows(page: Int, limit: Int, genres: String?): ApiResponse<List<TraktShowResponse>> = notConfigured()
    override suspend fun getFavoritedShows(
        page: Int,
        limit: Int,
        period: TimePeriod,
        genres: String?,
    ): ApiResponse<List<TraktShowsResponse>> = notConfigured()
    override suspend fun getMostWatchedShows(
        page: Int,
        limit: Int,
        period: TimePeriod,
        genres: String?,
    ): ApiResponse<List<TraktShowsResponse>> = notConfigured()
    override suspend fun getShowDetails(showId: Long): ApiResponse<TraktShowResponse> = notConfigured()
    override suspend fun getShowByTmdbId(tmdbId: Long): ApiResponse<List<TraktSearchResult>> =
        searchResults[tmdbId] ?: error("No search results set for TMDB id $tmdbId")

    override suspend fun searchShows(query: String, page: Int, limit: Int): ApiResponse<List<TraktSearchResult>> = notConfigured()
    override suspend fun getShowPeople(showId: Long): ApiResponse<TraktShowPeopleResponse> = notConfigured()
    override suspend fun getShowVideos(showId: Long): ApiResponse<List<TraktVideosResponse>> = notConfigured()
    override suspend fun getWatchedProgress(showId: Long): ApiResponse<TraktWatchedProgressResponse> = notConfigured()

    private fun notConfigured(): Nothing = error("FakeTraktShowsRemoteDataSource: the request is not configured")
}
