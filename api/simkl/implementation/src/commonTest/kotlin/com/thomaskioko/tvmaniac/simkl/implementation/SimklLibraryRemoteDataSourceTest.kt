package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.model.RemoteDroppedShow
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAddToListResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAllItemsResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklNotFoundBucket
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry
import com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds
import com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow
import com.thomaskioko.tvmaniac.simkl.testing.FakeSimklSyncRemoteDataSource
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

internal class SimklLibraryRemoteDataSourceTest {

    private val syncRemoteDataSource = FakeSimklSyncRemoteDataSource()
    private val source = SimklLibraryRemoteDataSource(syncRemoteDataSource)

    @Test
    fun `should report simkl as its provider`() {
        source.provider shouldBe SyncProviderSource.SIMKL
    }

    @Test
    fun `should follow the shows in plan to watch watching hold and completed given the lists`() = runTest {
        syncRemoteDataSource.setAllWatchedShows(
            ApiResponse.Success(
                SimklAllItemsResponse(
                    shows = listOf(
                        watchedShow(tmdbId = "1", status = "plantowatch"),
                        watchedShow(tmdbId = "2", status = "watching"),
                        watchedShow(tmdbId = "3", status = "hold"),
                        watchedShow(tmdbId = "4", status = "completed"),
                        watchedShow(tmdbId = "5", status = "dropped"),
                    ),
                ),
            ),
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.followedShows.map { it.tmdbId } shouldBe listOf(1L, 2L, 3L, 4L)
    }

    @Test
    fun `should return the shows with status dropped or notinteresting as the dropped list given the lists`() = runTest {
        syncRemoteDataSource.setAllWatchedShows(
            ApiResponse.Success(
                SimklAllItemsResponse(
                    shows = listOf(
                        watchedShow(tmdbId = "1", status = "watching"),
                        watchedShow(tmdbId = "5", status = "dropped", lastWatchedAt = "2025-03-01T00:00:00Z"),
                        watchedShow(tmdbId = "6", status = "notinteresting", lastWatchedAt = "2025-03-02T00:00:00Z"),
                    ),
                ),
            ),
        )

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.droppedShows shouldBe listOf(
            RemoteDroppedShow(tmdbId = 5, droppedAt = Instant.parse("2025-03-01T00:00:00Z")),
            RemoteDroppedShow(tmdbId = 6, droppedAt = Instant.parse("2025-03-02T00:00:00Z")),
        )
    }

    @Test
    fun `should return an empty dropped list given the library is empty`() = runTest {
        syncRemoteDataSource.setAllWatchedShows(ApiResponse.Success(SimklAllItemsResponse()))

        val libraryResponse = source.getLibrary()

        val success = libraryResponse.shouldBeInstanceOf<ApiResponse.Success<RemoteLibrary>>()
        success.body.droppedShows shouldBe emptyList()
    }

    @Test
    fun `should send no request given a show is added to the dropped list`() = runTest {
        val addResponse = source.addToDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        addResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 0
        syncRemoteDataSource.lastAddedToList.shouldBeNull()
    }

    @Test
    fun `should send no request given a show is removed from the dropped list`() = runTest {
        val removeResponse = source.removeFromDroppedShows(listOf(WatchlistShowIds(tmdbId = 1396)))

        removeResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundCount shouldBe 0
        syncRemoteDataSource.lastAddedToList.shouldBeNull()
    }

    @Test
    fun `should report that simkl keeps a show on its list given an episode is watched`() {
        source.isRemovingShowWhenEpisodeWatched shouldBe false
    }

    @Test
    fun `should send the tmdb id to the plan to watch list given a followed show`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(addToListResponse(notFound = 0)))

        source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        val request = syncRemoteDataSource.lastAddedToList.shouldNotBeNull()
        request.shows.map { it.ids.tmdb } shouldBe listOf("1396")
        request.shows.map { it.to } shouldBe listOf("plantowatch")
    }

    @Test
    fun `should send the simkl id given the show has a simkl id`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(addToListResponse(notFound = 0)))

        source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396, simklId = 17465)))

        val request = syncRemoteDataSource.lastAddedToList.shouldNotBeNull()
        request.shows.map { it.ids.simkl } shouldBe listOf(17465L)
        request.shows.map { it.ids.tmdb } shouldBe listOf("1396")
    }

    @Test
    fun `should send every followed show in one request given several are pending`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(addToListResponse(notFound = 0)))

        source.addToWatchlist(
            listOf(
                WatchlistShowIds(tmdbId = 1396),
                WatchlistShowIds(tmdbId = 87917, traktId = 1388),
            ),
        )

        val request = syncRemoteDataSource.lastAddedToList.shouldNotBeNull()
        request.shows.map { it.ids.tmdb } shouldBe listOf("1396", "87917")
    }

    @Test
    fun `should move a show to the dropped list given it is unfollowed`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(addToListResponse(notFound = 0)))

        source.removeFromWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        val request = syncRemoteDataSource.lastAddedToList.shouldNotBeNull()
        request.shows.map { it.ids.tmdb } shouldBe listOf("1396")
        request.shows.map { it.to } shouldBe listOf("dropped")
    }

    @Test
    fun `should report not found count given simkl could not match a show`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(addToListResponse(notFound = 2)))

        val result = source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        val success = result.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>()
        success.body.notFoundCount shouldBe 2
    }

    @Test
    fun `should report the tmdb ids of the shows that simkl did not find given add response`() = runTest {
        syncRemoteDataSource.setAddToListResponse(
            ApiResponse.Success(
                addToListResponse(notFoundIds = listOf(SimklShowIds(tmdb = "1396"), SimklShowIds(simkl = 17465))),
            ),
        )

        val watchlistResponse = source.addToWatchlist(
            listOf(
                WatchlistShowIds(tmdbId = 1396),
                WatchlistShowIds(tmdbId = 87917, simklId = 17465),
                WatchlistShowIds(tmdbId = 1399),
            ),
        )

        val success = watchlistResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>()
        success.body.notFoundCount shouldBe 2
        success.body.notFoundTmdbIds shouldBe setOf(1396L, 87917L)
    }

    @Test
    fun `should report no tmdb id given simkl finds every show`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Success(SimklAddToListResponse()))

        val watchlistResponse = source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        watchlistResponse.shouldBeInstanceOf<ApiResponse.Success<WatchlistSyncResult>>().body.notFoundTmdbIds shouldBe emptySet()
    }

    @Test
    fun `should preserve unauthenticated given the add has no session`() = runTest {
        syncRemoteDataSource.setAddToListResponse(ApiResponse.Unauthenticated)

        val result = source.addToWatchlist(listOf(WatchlistShowIds(tmdbId = 1396)))

        result.shouldBeInstanceOf<ApiResponse.Unauthenticated>()
    }
}

private fun addToListResponse(notFound: Int): SimklAddToListResponse =
    addToListResponse(notFoundIds = List(notFound) { SimklShowIds(tmdb = it.toString()) })

private fun addToListResponse(notFoundIds: List<SimklShowIds>): SimklAddToListResponse = SimklAddToListResponse(
    notFound = SimklNotFoundBucket(shows = notFoundIds.map { SimklShowEntry(ids = it) }),
)

private fun watchedShow(tmdbId: String, status: String, lastWatchedAt: String? = null): SimklWatchedShow = SimklWatchedShow(
    status = status,
    lastWatchedAt = lastWatchedAt,
    show = SimklShowEntry(ids = SimklShowIds(tmdb = tmdbId)),
)
