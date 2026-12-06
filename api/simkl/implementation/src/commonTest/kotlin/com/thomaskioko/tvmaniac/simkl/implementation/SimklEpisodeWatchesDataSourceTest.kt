package com.thomaskioko.tvmaniac.simkl.implementation

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAddHistoryResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklAllItemsResponse
import com.thomaskioko.tvmaniac.simkl.api.model.SimklRemoveHistoryResponse
import com.thomaskioko.tvmaniac.simkl.testing.FakeSimklSyncRemoteDataSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.time.Instant

internal class SimklEpisodeWatchesDataSourceTest {

    private val fakeRemote = FakeSimklSyncRemoteDataSource()
    private val dataSource = SimklEpisodeWatchesDataSource(syncRemoteDataSource = fakeRemote)

    @Test
    fun `should map show metadata and episodes given getAllWatchedShows returns watched show`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches shouldHaveSize 1
        val batch = batches.first()
        batch.tmdbId shouldBe 62417L
        batch.imdbId shouldBe "tt3579018"
        batch.title shouldBe "Emerald City"
        batch.providerShowId shouldBe "583436"
        batch.episodes shouldHaveSize 1
        val episode = batch.episodes.first()
        episode.seasonNumber shouldBe 1L
        episode.episodeNumber shouldBe 1L
        episode.watchedAt shouldBe Instant.parse("2024-09-01T09:10:11Z")
        episode.traktId.shouldBeNull()
        episode.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should report one page given Simkl returns watched shows`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE))

        dataSource.getAllWatchedShows(page = 1, limit = 100).pageCount shouldBe 1
    }

    @Test
    fun `should return a page with no shows given the second page is requested`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE))

        val batches = dataSource.getAllWatchedShows(page = 2, limit = 100).shows

        batches.shouldBeEmpty()
    }

    @Test
    fun `should return a page with no shows given Simkl is not signed in`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Unauthenticated)

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches.shouldBeEmpty()
    }

    @Test
    fun `should throw an error that maps to a network error given the history download is offline`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> { dataSource.getAllWatchedShows(page = 1, limit = 100) }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should throw an error that maps to a server error given the history download fails with a 503`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Error.HttpError(code = 503, errorBody = null, errorMessage = "HTTP 503"))

        val failure = shouldThrow<ApiHttpException> { dataSource.getAllWatchedShows(page = 1, limit = 100) }

        failure.code shouldBe 503
        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.ServerError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the upload is offline when entries are added`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> {
            dataSource.addEpisodeEntries(listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))))
        }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the upload is offline when entries are removed`() = runTest {
        fakeRemote.setRemoveHistoryResponse(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> {
            dataSource.removeEpisodeEntries(listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))))
        }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should skip episodes with null watched_at given show has episodes missing timestamps`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE_NULL_WATCHED_AT))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches shouldHaveSize 1
        batches.first().episodes.shouldBeEmpty()
    }

    @Test
    fun `should use tmdb id zero for showId given show has no tmdb id`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE_NO_TMDB))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches shouldHaveSize 1
        val batch = batches.first()
        batch.tmdbId.shouldBeNull()
        batch.episodes.first().showId shouldBe 0L
    }

    @Test
    fun `should add history entries given addEpisodeEntries receives watched entries`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Success(SimklAddHistoryResponse()))
        val entries = listOf(
            WatchedEpisodeEntry(
                showId = 583436L,
                episodeId = null,
                seasonNumber = 1L,
                episodeNumber = 1L,
                watchedAt = Instant.parse("2024-09-01T09:10:11Z"),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        dataSource.addEpisodeEntries(entries)
    }

    @Test
    fun `should carry a watched time on every serialized episode given entries are added`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Success(SimklAddHistoryResponse()))

        dataSource.addEpisodeEntries(
            listOf(
                watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z")),
                watchedEntry(episodeNumber = 2L, watchedAt = Instant.parse("2024-09-02T10:00:00Z")),
            ),
        )

        val episodes = fakeRemote.lastAddedHistory!!.shows.single().seasons.single().episodes
        episodes.map { it.watchedAt } shouldBe listOf("2024-09-01T09:10:11Z", "2024-09-02T10:00:00Z")

        val payload = Json.encodeToString(fakeRemote.lastAddedHistory!!)
        payload shouldContain """"number":1,"watched_at":"2024-09-01T09:10:11Z""""
        payload shouldContain """"number":2,"watched_at":"2024-09-02T10:00:00Z""""
    }

    @Test
    fun `should send the tmdb id given entries are added`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Success(SimklAddHistoryResponse()))

        dataSource.addEpisodeEntries(listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))))

        val ids = fakeRemote.lastAddedHistory!!.shows.single().ids
        ids.tmdb shouldBe "583436"
        ids.simkl.shouldBeNull()
    }

    @Test
    fun `should send the tmdb id given entries are removed`() = runTest {
        fakeRemote.setRemoveHistoryResponse(ApiResponse.Success(SimklRemoveHistoryResponse()))

        dataSource.removeEpisodeEntries(listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))))

        val ids = fakeRemote.lastRemovedHistory!!.shows.single().ids
        ids.tmdb shouldBe "583436"
        ids.simkl.shouldBeNull()
    }

    @Test
    fun `should report every entry as sent given the provider accepts the add or removal`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Success(SimklAddHistoryResponse()))
        fakeRemote.setRemoveHistoryResponse(ApiResponse.Success(SimklRemoveHistoryResponse()))
        val entries = listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z")))

        dataSource.addEpisodeEntries(entries) shouldBe entries
        dataSource.removeEpisodeEntries(entries) shouldBe entries
    }

    @Test
    fun `should report no entries as sent given the login has expired when entries are added`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Unauthenticated)

        dataSource.addEpisodeEntries(
            listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))),
        ).shouldBeEmpty()
    }

    @Test
    fun `should report no entries as sent given the login has expired when entries are removed`() = runTest {
        fakeRemote.setRemoveHistoryResponse(ApiResponse.Unauthenticated)

        dataSource.removeEpisodeEntries(
            listOf(watchedEntry(episodeNumber = 1L, watchedAt = Instant.parse("2024-09-01T09:10:11Z"))),
        ).shouldBeEmpty()
    }

    @Test
    fun `should send the placeholder given the watched time is unknown`() = runTest {
        fakeRemote.setAddHistoryResponse(ApiResponse.Success(SimklAddHistoryResponse()))

        dataSource.addEpisodeEntries(listOf(watchedEntry(episodeNumber = 1L, watchedAt = WatchedDate.UNKNOWN)))

        fakeRemote.lastAddedHistory!!.shows.single().seasons.single().episodes.single().watchedAt shouldBe
            "1970-01-01T00:00:01Z"
    }

    @Test
    fun `should read back as the unknown sentinel given a pulled timestamp is the documented placeholder`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE_PLACEHOLDER_WATCHED_AT))

        val episode = dataSource.getAllWatchedShows(page = 1, limit = 100).shows.single().episodes.single()

        episode.watchedAt shouldBe WatchedDate.UNKNOWN
    }

    @Test
    fun `should read back as the unknown sentinel given a pulled timestamp predates the year 2000`() = runTest {
        fakeRemote.setAllWatchedShows(ApiResponse.Success(SIMKL_RESPONSE_1999_WATCHED_AT))

        val episode = dataSource.getAllWatchedShows(page = 1, limit = 100).shows.single().episodes.single()

        episode.watchedAt shouldBe WatchedDate.UNKNOWN
    }

    private fun watchedEntry(episodeNumber: Long, watchedAt: Instant) = WatchedEpisodeEntry(
        showId = 583436L,
        episodeId = null,
        seasonNumber = 1L,
        episodeNumber = episodeNumber,
        watchedAt = watchedAt,
        pendingAction = PendingAction.NOTHING,
    )

    @Test
    fun `should remove history entries given removeEpisodeEntries receives watched entries`() = runTest {
        fakeRemote.setRemoveHistoryResponse(ApiResponse.Success(SimklRemoveHistoryResponse()))
        val entries = listOf(
            WatchedEpisodeEntry(
                showId = 583436L,
                episodeId = null,
                seasonNumber = 1L,
                episodeNumber = 1L,
                watchedAt = Instant.parse("2024-09-01T09:10:11Z"),
                pendingAction = PendingAction.NOTHING,
            ),
        )

        dataSource.removeEpisodeEntries(entries)
    }
}

private val SIMKL_RESPONSE = SimklAllItemsResponse(
    shows = listOf(
        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow(
            status = "completed",
            show = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry(
                title = "Emerald City",
                ids = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds(
                    simkl = 583436L,
                    tmdb = "62417",
                    imdb = "tt3579018",
                    tvdb = "295779",
                ),
            ),
            seasons = listOf(
                com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedSeason(
                    number = 1,
                    episodes = listOf(
                        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedEpisode(
                            number = 1,
                            watchedAt = "2024-09-01T09:10:11Z",
                        ),
                    ),
                ),
            ),
        ),
    ),
)

private val SIMKL_RESPONSE_NULL_WATCHED_AT = SimklAllItemsResponse(
    shows = listOf(
        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow(
            status = "watching",
            show = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry(
                title = "No Timestamp Show",
                ids = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds(simkl = 100L, tmdb = "99"),
            ),
            seasons = listOf(
                com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedSeason(
                    number = 1,
                    episodes = listOf(
                        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedEpisode(number = 1, watchedAt = null),
                    ),
                ),
            ),
        ),
    ),
)

private val SIMKL_RESPONSE_PLACEHOLDER_WATCHED_AT = SimklAllItemsResponse(
    shows = listOf(
        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow(
            status = "watching",
            show = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry(
                title = "Undated Show",
                ids = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds(simkl = 300L, tmdb = "77"),
            ),
            seasons = listOf(
                com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedSeason(
                    number = 1,
                    episodes = listOf(
                        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedEpisode(
                            number = 1,
                            watchedAt = "1970-01-01T00:00:01Z",
                        ),
                    ),
                ),
            ),
        ),
    ),
)

private val SIMKL_RESPONSE_1999_WATCHED_AT = SimklAllItemsResponse(
    shows = listOf(
        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow(
            status = "watching",
            show = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry(
                title = "Old Show",
                ids = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds(simkl = 301L, tmdb = "78"),
            ),
            seasons = listOf(
                com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedSeason(
                    number = 1,
                    episodes = listOf(
                        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedEpisode(
                            number = 1,
                            watchedAt = "1999-06-15T20:00:00Z",
                        ),
                    ),
                ),
            ),
        ),
    ),
)

private val SIMKL_RESPONSE_NO_TMDB = SimklAllItemsResponse(
    shows = listOf(
        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedShow(
            status = "watching",
            show = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowEntry(
                title = "No TMDB Show",
                ids = com.thomaskioko.tvmaniac.simkl.api.model.SimklShowIds(simkl = 200L, imdb = "tt9999"),
            ),
            seasons = listOf(
                com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedSeason(
                    number = 1,
                    episodes = listOf(
                        com.thomaskioko.tvmaniac.simkl.api.model.SimklWatchedEpisode(number = 1, watchedAt = "2024-01-01T00:00:00Z"),
                    ),
                ),
            ),
        ),
    ),
)
