package com.thomaskioko.trakt.service.implementation.sync

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteFollowedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.trakt.api.model.IdsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.ShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddRemoveShowFromListResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddShowToListResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktAddedShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktDeletedShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktExistingShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktFollowedShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenItemResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktHiddenSection
import com.thomaskioko.tvmaniac.trakt.api.model.TraktListResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktNotFoundShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktRemoveHiddenShowsResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShow
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktListRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktUserRemoteDataSource
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

class TraktLibraryRemoteDataSourceTest {

    private val remoteDataSource = FakeTraktListRemoteDataSource()
    private val userRemoteDataSource = FakeTraktUserRemoteDataSource()
    private val source = TraktLibraryRemoteDataSource(remoteDataSource, userRemoteDataSource)

    @Test
    fun `should report trakt as its provider`() {
        source.provider shouldBe SyncProviderSource.TRAKT
    }

    @Test
    fun `should report that trakt removes a show from the watchlist given an episode is watched`() {
        source.isRemovingShowWhenEpisodeWatched shouldBe true
    }

    @Test
    fun `should map followed shows to watchlist shows given successful response`() = runTest {
        remoteDataSource.setWatchList(
            ApiResponse.Success(
                listOf(
                    followedShow(traktId = 1, tmdbId = 10, title = "Severance", year = 2022, listedAt = "2025-01-01T00:00:00Z"),
                ),
            ),
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.followedShows shouldBe listOf(
            RemoteFollowedShow(
                tmdbId = 10,
                imdbId = null,
                providerShowId = "1",
                provider = SyncProviderSource.TRAKT,
                title = "Severance",
                year = 2022,
                followedAt = Instant.parse("2025-01-01T00:00:00Z"),
            ),
        )
    }

    @Test
    fun `should report not found count given add response`() = runTest {
        remoteDataSource.setAddShowsToWatchList(ApiResponse.Success(addResponse(notFound = 2)))

        val result = source.addToWatchlist(
            listOf(
                WatchlistShowIds(tmdbId = 1),
                WatchlistShowIds(tmdbId = 2),
                WatchlistShowIds(tmdbId = 3),
            ),
        )

        val success = result.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>()
        success.body.notFoundCount shouldBe 2
    }

    @Test
    fun `should report the tmdb ids of the shows that the provider did not find given add response`() = runTest {
        remoteDataSource.setAddShowsToWatchList(
            ApiResponse.Success(
                addResponse(notFoundIds = listOf(TraktShowIds(tmdbId = 1), TraktShowIds(traktId = 20))),
            ),
        )

        val watchlistResponse = source.addToWatchlist(
            listOf(
                WatchlistShowIds(tmdbId = 1),
                WatchlistShowIds(tmdbId = 2, traktId = 20),
                WatchlistShowIds(tmdbId = 3),
            ),
        )

        val success = watchlistResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>()
        success.body.notFoundCount shouldBe 2
        success.body.notFoundTmdbIds shouldBe setOf(1L, 2L)
    }

    @Test
    fun `should report no tmdb id given the provider finds every show`() = runTest {
        remoteDataSource.setAddShowsToWatchList(ApiResponse.Success(addResponse(notFoundIds = emptyList())))

        val watchlistResponse = source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1), WatchlistShowIds(tmdbId = 2, traktId = 20)))

        watchlistResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundTmdbIds shouldBe emptySet()
    }

    @Test
    fun `should send the tmdb id given the show has no trakt id`() = runTest {
        remoteDataSource.setAddShowsToWatchList(ApiResponse.Success(addResponse(notFound = 0)))

        source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        remoteDataSource.addedShows() shouldBe listOf(TraktShowIds(tmdbId = 1396))
    }

    @Test
    fun `should send the trakt id given the show has one`() = runTest {
        remoteDataSource.setAddShowsToWatchList(ApiResponse.Success(addResponse(notFound = 0)))

        source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396, traktId = 1388)))

        remoteDataSource.addedShows() shouldBe listOf(TraktShowIds(traktId = 1388))
    }

    @Test
    fun `should send the tmdb id given a removal for a show with no trakt id`() = runTest {
        remoteDataSource.setRemoveShowsFromWatchList(ApiResponse.Success(removeResponse(notFound = 0)))

        source.removeFromWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        remoteDataSource.removedShows() shouldBe listOf(TraktShowIds(tmdbId = 1396))
    }

    @Test
    fun `should report not found count given remove response`() = runTest {
        remoteDataSource.setRemoveShowsFromWatchList(ApiResponse.Success(removeResponse(notFound = 1)))

        val result = source.removeFromWatchlist(listOf(WatchlistShowIds(tmdbId = 9)))

        val success = result.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>()
        success.body.notFoundCount shouldBe 1
    }

    @Test
    fun `should preserve unauthenticated given watchlist pull has no session`() = runTest {
        remoteDataSource.setWatchList(ApiResponse.Unauthenticated)

        val libraryResponse = source.getLibrary()

        libraryResponse.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
    }

    @Test
    fun `should map hidden dropped shows to dropped shows given successful response`() = runTest {
        userRemoteDataSource.setHiddenShows(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(listOf(hiddenShow(tmdbId = 20, hiddenAt = "2025-02-01T00:00:00Z"))),
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.droppedShows shouldBe listOf(
            RemoteDroppedShow(tmdbId = 20, droppedAt = Instant.parse("2025-02-01T00:00:00Z")),
        )
    }

    @Test
    fun `should skip a dropped show with no tmdb id given successful response`() = runTest {
        userRemoteDataSource.setHiddenShows(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(listOf(hiddenShow(tmdbId = null, hiddenAt = "2025-02-01T00:00:00Z"))),
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.droppedShows shouldBe emptyList()
    }

    @Test
    fun `should read every page of the dropped list given the response has a page count`() = runTest {
        userRemoteDataSource.setHiddenShows(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(listOf(hiddenShow(tmdbId = 20, hiddenAt = "2025-02-01T00:00:00Z")), pageCount = 2),
            page = 1,
        )
        userRemoteDataSource.setHiddenShows(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(listOf(hiddenShow(tmdbId = 21, hiddenAt = "2025-02-02T00:00:00Z")), pageCount = 2),
            page = 2,
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.droppedShows.map { it.tmdbId } shouldBe listOf(20L, 21L)
    }

    @Test
    fun `should fail the pull given the dropped request fails`() = runTest {
        remoteDataSource.setWatchList(
            ApiResponse.Success(
                listOf(followedShow(traktId = 1, tmdbId = 10, title = "Severance", year = 2022, listedAt = "2025-01-01T00:00:00Z")),
            ),
        )
        userRemoteDataSource.setHiddenShows(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null),
        )

        val libraryResponse = source.getLibrary()

        libraryResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
    }

    @Test
    fun `should fail the pull given the watchlist request fails`() = runTest {
        remoteDataSource.setWatchList(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null))

        val libraryResponse = source.getLibrary()

        libraryResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
    }

    @Test
    fun `should add the show to the dropped and calendar lists given a dropped show`() = runTest {
        val addResponse = source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396, traktId = 1388)))

        addResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 0
        userRemoteDataSource.addedHiddenShows() shouldBe listOf(
            TraktHiddenSection.Dropped to listOf(TraktShowIds(traktId = 1388)),
            TraktHiddenSection.Calendar to listOf(TraktShowIds(traktId = 1388)),
        )
    }

    @Test
    fun `should send the tmdb id given a dropped show with no trakt id`() = runTest {
        source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        userRemoteDataSource.addedHiddenShows().map { it.second } shouldBe
            listOf(listOf(TraktShowIds(tmdbId = 1396)), listOf(TraktShowIds(tmdbId = 1396)))
    }

    @Test
    fun `should not send the calendar request given the dropped request fails`() = runTest {
        userRemoteDataSource.setAddHiddenShowsResponse(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null),
        )

        val addResponse = source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        addResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
        userRemoteDataSource.addedHiddenShows().map { it.first } shouldBe listOf(TraktHiddenSection.Dropped)
    }

    @Test
    fun `should report not found count given the dropped request cannot match a show`() = runTest {
        userRemoteDataSource.setAddHiddenShowsResponse(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(
                TraktAddHiddenShowsResponse(
                    added = TraktAddedShowsResponse(shows = 0),
                    notFound = notFoundShows(count = 1),
                ),
            ),
        )

        val addResponse = source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        addResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 1
    }

    @Test
    fun `should remove the show from the dropped and calendar lists given a followed show`() = runTest {
        val removeResponse = source.removeFromDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396, traktId = 1388)))

        removeResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 0
        userRemoteDataSource.removedHiddenShows() shouldBe listOf(
            TraktHiddenSection.Dropped to listOf(TraktShowIds(traktId = 1388)),
            TraktHiddenSection.Calendar to listOf(TraktShowIds(traktId = 1388)),
        )
    }

    @Test
    fun `should not send the calendar remove request given the dropped remove request fails`() = runTest {
        userRemoteDataSource.setRemoveHiddenShowsResponse(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null),
        )

        val removeResponse = source.removeFromDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        removeResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
        userRemoteDataSource.removedHiddenShows().map { it.first } shouldBe listOf(TraktHiddenSection.Dropped)
    }

    @Test
    fun `should report not found count given the dropped remove request cannot match a show`() = runTest {
        userRemoteDataSource.setRemoveHiddenShowsResponse(
            section = TraktHiddenSection.Dropped,
            response = ApiResponse.Success(
                TraktRemoveHiddenShowsResponse(
                    deleted = TraktDeletedShowsResponse(shows = 0),
                    notFound = notFoundShows(count = 2),
                ),
            ),
        )

        val removeResponse = source.removeFromDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        removeResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 2
    }

    @Test
    fun `should return the failure given the dropped request succeeds and the calendar request fails`() = runTest {
        userRemoteDataSource.setAddHiddenShowsResponse(
            section = TraktHiddenSection.Calendar,
            response = ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null),
        )

        val addResponse = source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        addResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
        userRemoteDataSource.addedHiddenShows().map { it.first } shouldBe
            listOf(TraktHiddenSection.Dropped, TraktHiddenSection.Calendar)
    }

    @Test
    fun `should return the failure given the dropped remove request succeeds and the calendar remove request fails`() = runTest {
        userRemoteDataSource.setRemoveHiddenShowsResponse(
            section = TraktHiddenSection.Calendar,
            response = ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = null),
        )

        val removeResponse = source.removeFromDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        removeResponse.shouldBeInstanceOf<ApiResponse.Error.HttpError<*>>().code shouldBe 500
        userRemoteDataSource.removedHiddenShows().map { it.first } shouldBe
            listOf(TraktHiddenSection.Dropped, TraktHiddenSection.Calendar)
    }
}

private fun hiddenShow(tmdbId: Long?, hiddenAt: String): TraktHiddenItemResponse = TraktHiddenItemResponse(
    hiddenAt = hiddenAt,
    type = "show",
    show = TraktShowResponse(
        title = "Severance",
        ids = ShowIds(trakt = 1, tmdb = tmdbId),
    ),
)

private fun followedShow(
    traktId: Long,
    tmdbId: Long,
    title: String,
    year: Int?,
    listedAt: String,
): TraktFollowedShowResponse = TraktFollowedShowResponse(
    rank = 1,
    id = traktId.toInt(),
    listedAt = listedAt,
    type = "show",
    show = ShowResponse(
        title = title,
        year = year,
        ids = IdsResponse(slug = "slug-$traktId", trakt = traktId, tmdb = tmdbId),
    ),
)

private fun notFoundShows(count: Int): TraktNotFoundShowsResponse = TraktNotFoundShowsResponse(
    shows = List(count) { TraktShow(ids = TraktShowIds(traktId = it.toLong(), tmdbId = it.toLong())) },
)

private fun addResponse(notFound: Int): TraktAddShowToListResponse = addResponse(notFoundShows(notFound))

private fun addResponse(notFoundIds: List<TraktShowIds>): TraktAddShowToListResponse =
    addResponse(TraktNotFoundShowsResponse(shows = notFoundIds.map { TraktShow(ids = it) }))

private fun addResponse(notFound: TraktNotFoundShowsResponse): TraktAddShowToListResponse = TraktAddShowToListResponse(
    added = TraktAddedShowsResponse(shows = 0),
    existing = TraktExistingShowsResponse(shows = 0),
    notFound = notFound,
    list = TraktListResponse(itemCount = 0, updateAdd = ""),
)

private fun removeResponse(notFound: Int): TraktAddRemoveShowFromListResponse = TraktAddRemoveShowFromListResponse(
    deleted = TraktDeletedShowsResponse(shows = 0),
    notFound = notFoundShows(notFound),
    list = TraktListResponse(itemCount = 0, updateAdd = ""),
)
