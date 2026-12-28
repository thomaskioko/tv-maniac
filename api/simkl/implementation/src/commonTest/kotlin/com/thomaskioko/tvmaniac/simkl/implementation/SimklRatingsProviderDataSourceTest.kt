package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.getOrThrow
import com.thomaskioko.tvmaniac.data.ratings.api.CommunityRating
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAddRatingsResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatingValue
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatings
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRatingsCountBucket
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRemoveRatingsResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowSummaryResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklUserRatedShow
import com.thomaskioko.tvmaniac.simkl.api.model.SimklUserRatingsResponse
import com.thomaskioko.tvmaniac.simkl.testing.FakeSimklRatingsRemoteDataSource
import com.thomaskioko.tvmaniac.simkl.testing.FakeSimklShowsRemoteDataSource
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SimklRatingsProviderDataSourceTest {

    private val remoteDataSource = FakeSimklRatingsRemoteDataSource()
    private val showsRemoteDataSource = FakeSimklShowsRemoteDataSource()
    private val source = SimklRatingsSyncProviderDataSource(remoteDataSource, showsRemoteDataSource)

    @Test
    fun `should return the user rating for the matching simkl id`() = runTest {
        remoteDataSource.setUserShowRatingsResponse(
            ApiResponse.Success(
                SimklUserRatingsResponse(
                    shows = listOf(
                        userRatedShow(simklId = 10, rating = 6),
                        userRatedShow(simklId = 20, rating = 9),
                    ),
                ),
            ),
        )

        source.getShowUserRating(providerShowId = 20).getOrThrow() shouldBe 9
    }

    @Test
    fun `should return the simkl id given simkl knows the tmdb id`() = runTest {
        showsRemoteDataSource.setSimklIdResponse(ApiResponse.Success(17465L))

        source.findProviderShowId(tmdbId = 1399).getOrThrow() shouldBe 17465L
        showsRemoteDataSource.lastFindSimklIdTmdbId shouldBe 1399L
    }

    @Test
    fun `should return null user rating given no simkl id matches`() = runTest {
        remoteDataSource.setUserShowRatingsResponse(
            ApiResponse.Success(SimklUserRatingsResponse(shows = listOf(userRatedShow(simklId = 10, rating = 6)))),
        )

        source.getShowUserRating(providerShowId = 99).getOrThrow().shouldBeNull()
    }

    @Test
    fun `should key every user rating by its tmdb id`() = runTest {
        remoteDataSource.setUserShowRatingsResponse(
            ApiResponse.Success(
                SimklUserRatingsResponse(
                    shows = listOf(
                        userRatedShow(simklId = 10, rating = 6, tmdbId = "111"),
                        userRatedShow(simklId = 20, rating = 9, tmdbId = "222"),
                    ),
                ),
            ),
        )

        val ratings = source.getShowUserRatings().getOrThrow()

        ratings.map { it.tmdbId } shouldBe listOf(111L, 222L)
        ratings.map { it.userRating } shouldBe listOf(6, 9)
    }

    @Test
    fun `should leave out a user rating whose tmdb id is missing or not a number`() = runTest {
        remoteDataSource.setUserShowRatingsResponse(
            ApiResponse.Success(
                SimklUserRatingsResponse(
                    shows = listOf(
                        userRatedShow(simklId = 10, rating = 6),
                        userRatedShow(simklId = 20, rating = 7, tmdbId = "not-a-number"),
                        userRatedShow(simklId = 30, rating = 9, tmdbId = "333"),
                    ),
                ),
            ),
        )

        source.getShowUserRatings().getOrThrow().map { it.tmdbId } shouldBe listOf(333L)
    }

    private fun userRatedShow(simklId: Long, rating: Int, tmdbId: String? = null): SimklUserRatedShow =
        SimklUserRatedShow(
            userRating = rating,
            ratedAt = "2026-01-01T00:00:00Z",
            show = SimklShowEntry(ids = SimklShowIds(simkl = simklId, tmdb = tmdbId)),
        )

    @Test
    fun `should report simkl as its provider`() {
        source.provider shouldBe SyncProviderSource.SIMKL
    }

    @Test
    fun `should map add rating response to success given simkl accepts the rating`() = runTest {
        remoteDataSource.setAddRatingsResponse(ApiResponse.Success(SimklAddRatingsResponse(added = SimklRatingsCountBucket(shows = 1))))

        val result = source.addShowRating(tmdbId = 10, rating = 8)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }

    @Test
    fun `should map remove rating response to success given simkl accepts the removal`() = runTest {
        remoteDataSource.setRemoveRatingsResponse(
            ApiResponse.Success(SimklRemoveRatingsResponse(deleted = SimklRatingsCountBucket(shows = 1))),
        )

        val result = source.removeShowRating(tmdbId = 10)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }

    @Test
    fun `should preserve unauthenticated given add rating has no session`() = runTest {
        remoteDataSource.setAddRatingsResponse(ApiResponse.Unauthenticated)

        val result = source.addShowRating(tmdbId = 10, rating = 8)

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
    }

    @Test
    fun `should preserve http error given remove rating fails`() = runTest {
        remoteDataSource.setRemoveRatingsResponse(ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "not found"))

        val result = source.removeShowRating(tmdbId = 10)

        val error = result.shouldBeInstanceOf<ApiResponse.Error.HttpError<Unit>>()
        error.code shouldBe 404
    }

    @Test
    fun `should map show summary to community rating given simkl returns a rating`() = runTest {
        remoteDataSource.setShowSummaryResponse(
            ApiResponse.Success(SimklShowSummaryResponse(ratings = SimklRatings(simkl = SimklRatingValue(rating = 7.9, votes = 4321)))),
        )

        val result = source.getShowCommunityRating(providerShowId = 39687)

        val success = result.shouldBeInstanceOf<ApiResponse.Success<CommunityRating>>()
        success.body shouldBe CommunityRating(rating = 7.9, votes = 4321)
    }

    @Test
    fun `should return http error given simkl show summary has no rating`() = runTest {
        remoteDataSource.setShowSummaryResponse(ApiResponse.Success(SimklShowSummaryResponse(ratings = null)))

        val rating = source.getShowCommunityRating(providerShowId = 39687)

        rating.shouldBeInstanceOf<ApiResponse.Error.HttpError<CommunityRating>>().service shouldBe ApiService.Simkl
    }

    @Test
    fun `should keep the service given the simkl show summary request fails`() = runTest {
        remoteDataSource.setShowSummaryResponse(
            ApiResponse.Error.HttpError(code = 401, errorBody = null, errorMessage = "HTTP 401", service = ApiService.Simkl),
        )

        val rating = source.getShowCommunityRating(providerShowId = 39687)

        rating.shouldBeInstanceOf<ApiResponse.Error.HttpError<CommunityRating>>().service shouldBe ApiService.Simkl
    }

    @Test
    fun `should return success without calling remote source given season rating is added`() = runTest {
        remoteDataSource.setAddRatingsResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "unsupported"))

        val result = source.addSeasonRating(seasonTmdbId = 10, rating = 8)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }

    @Test
    fun `should return success without calling remote source given season rating is removed`() = runTest {
        remoteDataSource.setRemoveRatingsResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "unsupported"))

        val result = source.removeSeasonRating(seasonTmdbId = 10)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }

    @Test
    fun `should return success without calling remote source given episode rating is added`() = runTest {
        remoteDataSource.setAddRatingsResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "unsupported"))

        val result = source.addEpisodeRating(episodeTmdbId = 20, rating = 9)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }

    @Test
    fun `should return success without calling remote source given episode rating is removed`() = runTest {
        remoteDataSource.setRemoveRatingsResponse(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "unsupported"))

        val result = source.removeEpisodeRating(episodeTmdbId = 20)

        result.shouldBeInstanceOf<ApiResponse.Success<Unit>>()
    }
}
