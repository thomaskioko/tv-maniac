package com.thomaskioko.tvmaniac.trakt.testing

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.trakt.api.TraktUserRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddedShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktDeletedShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktFavoriteShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenItemResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenSection
import com.thomaskioko.tvmaniac.trakt.api.model.TraktNotFoundShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktPersonalListsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktRemoveHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktUserResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktUserStatsResponse

public class FakeTraktUserRemoteDataSource : TraktUserRemoteDataSource {

    private var userResponse: ApiResponse<TraktUserResponse>? = null
    private var userStatsResponse: ApiResponse<TraktUserStatsResponse>? = null
    private var userListResponse: List<TraktPersonalListsResponse> = emptyList()
    private var hiddenProgressWatchedResponse: ApiResponse<List<TraktHiddenItemResponse>> =
        ApiResponse.Success(emptyList())
    private var favoriteShowsResponse: ApiResponse<List<TraktFavoriteShowResponse>> =
        ApiResponse.Success(emptyList())

    private val hiddenShowsResponses =
        mutableMapOf<Pair<TraktHiddenSection, Int>, ApiResponse<List<TraktHiddenItemResponse>>>()
    private val addHiddenShowsResponses = mutableMapOf<TraktHiddenSection, ApiResponse<TraktAddHiddenShowsResponse>>()
    private val removeHiddenShowsResponses = mutableMapOf<TraktHiddenSection, ApiResponse<TraktRemoveHiddenShowsResponse>>()
    private val addedHiddenShows = mutableListOf<Pair<TraktHiddenSection, List<TraktShowIds>>>()
    private val removedHiddenShows = mutableListOf<Pair<TraktHiddenSection, List<TraktShowIds>>>()

    private var hiddenProgressWatchedInvocations: Int = 0

    public fun setUser(response: ApiResponse<TraktUserResponse>) {
        userResponse = response
    }

    public fun setUserStats(response: ApiResponse<TraktUserStatsResponse>) {
        userStatsResponse = response
    }

    public fun setUserList(response: List<TraktPersonalListsResponse>) {
        userListResponse = response
    }

    public fun setHiddenProgressWatched(response: ApiResponse<List<TraktHiddenItemResponse>>) {
        hiddenProgressWatchedResponse = response
    }

    public fun setFavoriteShows(response: ApiResponse<List<TraktFavoriteShowResponse>>) {
        favoriteShowsResponse = response
    }

    public fun setHiddenShows(
        section: TraktHiddenSection,
        response: ApiResponse<List<TraktHiddenItemResponse>>,
        page: Int = 1,
    ) {
        hiddenShowsResponses[section to page] = response
    }

    public fun setAddHiddenShowsResponse(
        section: TraktHiddenSection,
        response: ApiResponse<TraktAddHiddenShowsResponse>,
    ) {
        addHiddenShowsResponses[section] = response
    }

    public fun setRemoveHiddenShowsResponse(
        section: TraktHiddenSection,
        response: ApiResponse<TraktRemoveHiddenShowsResponse>,
    ) {
        removeHiddenShowsResponses[section] = response
    }

    public fun addedHiddenShows(): List<Pair<TraktHiddenSection, List<TraktShowIds>>> = addedHiddenShows

    public fun removedHiddenShows(): List<Pair<TraktHiddenSection, List<TraktShowIds>>> = removedHiddenShows

    public fun hiddenProgressWatchedInvocations(): Int = hiddenProgressWatchedInvocations

    public fun clearInvocations() {
        hiddenProgressWatchedInvocations = 0
    }

    override suspend fun getUser(userId: String): ApiResponse<TraktUserResponse> =
        userResponse ?: error("FakeTraktUserRemoteDataSource.userResponse not configured")

    override suspend fun getUserStats(userId: String): ApiResponse<TraktUserStatsResponse> =
        userStatsResponse ?: error("FakeTraktUserRemoteDataSource.userStatsResponse not configured")

    override suspend fun getUserList(userId: String): List<TraktPersonalListsResponse> =
        userListResponse

    override suspend fun getFavoriteShows(userId: String): ApiResponse<List<TraktFavoriteShowResponse>> =
        favoriteShowsResponse

    override suspend fun getHiddenProgressWatched(type: String): ApiResponse<List<TraktHiddenItemResponse>> {
        hiddenProgressWatchedInvocations++
        return hiddenProgressWatchedResponse
    }

    override suspend fun getHiddenShows(
        section: TraktHiddenSection,
        page: Int,
        limit: Int,
    ): ApiResponse<List<TraktHiddenItemResponse>> =
        hiddenShowsResponses[section to page] ?: ApiResponse.Success(emptyList())

    override suspend fun addHiddenShows(
        section: TraktHiddenSection,
        shows: List<TraktShowIds>,
    ): ApiResponse<TraktAddHiddenShowsResponse> {
        addedHiddenShows += section to shows
        return addHiddenShowsResponses[section] ?: ApiResponse.Success(
            TraktAddHiddenShowsResponse(
                added = TraktAddedShowsResponse(shows = 0),
                notFound = TraktNotFoundShowsResponse(shows = emptyList()),
            ),
        )
    }

    override suspend fun removeHiddenShows(
        section: TraktHiddenSection,
        shows: List<TraktShowIds>,
    ): ApiResponse<TraktRemoveHiddenShowsResponse> {
        removedHiddenShows += section to shows
        return removeHiddenShowsResponses[section] ?: ApiResponse.Success(
            TraktRemoveHiddenShowsResponse(
                deleted = TraktDeletedShowsResponse(shows = 0),
                notFound = TraktNotFoundShowsResponse(shows = emptyList()),
            ),
        )
    }
}
