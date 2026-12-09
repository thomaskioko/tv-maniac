package com.thomaskioko.trakt.service.implementation.sync

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import com.thomaskioko.tvmaniac.trakt.api.model.ShowIds
import com.thomaskioko.tvmaniac.trakt.api.model.TraktShowResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedEpisodeResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedSeasonResponse
import com.thomaskioko.tvmaniac.trakt.api.model.TraktWatchedShowResponse
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktEpisodeHistoryRemoteDataSource
import com.thomaskioko.tvmaniac.trakt.testing.FakeTraktSyncRemoteDataSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

internal class TraktEpisodeWatchesDataSourceTest {

    private val fakeSync = FakeTraktSyncRemoteDataSource()
    private val fakeHistory = FakeTraktEpisodeHistoryRemoteDataSource()
    private val followedShowsDao = FakeFollowedShowsDao()
    private val dataSource = TraktEpisodeWatchesDataSource(
        remoteDataSource = fakeHistory,
        syncRemoteDataSource = fakeSync,
        followedShowsDao = followedShowsDao,
    )

    @Test
    fun `should request extended progress and map seasons and episodes given watched shows returned`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(BREAKING_BAD)))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        fakeSync.watchedShowsExtended(1) shouldBe "progress"
        batches shouldHaveSize 1
        val batch = batches.first()
        batch.tmdbId shouldBe 1396L
        batch.imdbId shouldBe "tt0903747"
        batch.title shouldBe "Breaking Bad"
        batch.providerShowId shouldBe "1388"
        batch.episodes shouldHaveSize 2
        val episode = batch.episodes.first()
        episode.showId shouldBe 1396L
        episode.seasonNumber shouldBe 1L
        episode.episodeNumber shouldBe 1L
        episode.watchedAt shouldBe Instant.parse("2026-04-25T20:00:00.000Z")
        episode.traktId.shouldBeNull()
        episode.pendingAction shouldBe PendingAction.NOTHING
    }

    @Test
    fun `should return the page count and the number of shows Trakt sent given the mapping removes a show`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(BREAKING_BAD, SHOW_WITHOUT_SEASONS), pageCount = 3))

        val page = dataSource.getAllWatchedShows(page = 1, limit = 100)

        page.shows shouldHaveSize 1
        page.providerShowCount shouldBe 2
        page.pageCount shouldBe 3
    }

    @Test
    fun `should return no page count given the response has no page count`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(BREAKING_BAD)))

        dataSource.getAllWatchedShows(page = 1, limit = 100).pageCount.shouldBeNull()
    }

    @Test
    fun `should return the page count given the metadata response has a show with no TMDB id`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(SHOW_WITHOUT_TMDB_ID), pageCount = 2))

        val page = dataSource.getWatchedShowMetadata(page = 1, limit = 100)

        page.shows.shouldBeEmpty()
        page.providerShowCount shouldBe 1
        page.pageCount shouldBe 2
    }

    @Test
    fun `should return a page with no shows given Trakt is not signed in`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Unauthenticated)

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches.shouldBeEmpty()
    }

    @Test
    fun `should throw given getAllWatchedShows returns error`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"))

        val failure = shouldThrow<ApiHttpException> {
            dataSource.getAllWatchedShows(page = 1, limit = 100)
        }

        failure.code shouldBe 500
        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.ServerError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the history download is offline`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> { dataSource.getAllWatchedShows(page = 1, limit = 100) }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the upload is offline when entries are added`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        fakeHistory.setAddResponse(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> {
            dataSource.addEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))
        }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the upload is offline when entries are removed`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        fakeHistory.setRemoveResponse(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> {
            dataSource.removeEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))
        }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should throw an error that maps to a network error given the episodes of a show fail to download`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        fakeHistory.setShowEpisodeWatches(ApiResponse.Error.OfflineError())

        val failure = shouldThrow<Exception> { dataSource.getShowEpisodeWatches(TMDB_ID) }

        failure.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should skip episodes with null last_watched_at given show has episodes missing timestamps`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(SHOW_WITH_NULL_WATCHED_AT)))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches shouldHaveSize 1
        batches.first().episodes.shouldBeEmpty()
    }

    @Test
    fun `should drop show given seasons are null`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(SHOW_WITHOUT_SEASONS)))

        val batches = dataSource.getAllWatchedShows(page = 1, limit = 100).shows

        batches.shouldBeEmpty()
    }

    @Test
    fun `should send the local watched time unchanged given the mark carries a date`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        dataSource.addEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))

        fakeHistory.lastAddedItems!!.shows!!.single().seasons!!.single().episodes.single().watchedAt shouldBe
            "2026-04-25T20:00:00Z"
    }

    @Test
    fun `should send the unknown literal given the watched time is unknown`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        dataSource.addEpisodeEntries(listOf(watchedEntry(WatchedDate.UNKNOWN)))

        fakeHistory.lastAddedItems!!.shows!!.single().seasons!!.single().episodes.single().watchedAt shouldBe "unknown"
    }

    @Test
    fun `should send the trakt id of the show given entries are added`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        dataSource.addEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))

        fakeHistory.lastAddedItems!!.shows!!.single().ids.traktId shouldBe TRAKT_ID
    }

    @Test
    fun `should send the trakt id of the show given entries are removed`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        dataSource.removeEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))

        fakeHistory.lastRemovedItems!!.shows!!.single().ids.traktId shouldBe TRAKT_ID
    }

    @Test
    fun `should skip the show given it has no trakt id`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = null)

        dataSource.addEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))))

        fakeHistory.lastAddedItems.shouldBeNull()
    }

    @Test
    fun `should report the show as not sent given it has no trakt id`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = null)
        val entries = listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z")))

        dataSource.addEpisodeEntries(entries).shouldBeEmpty()
        dataSource.removeEpisodeEntries(entries).shouldBeEmpty()
    }

    @Test
    fun `should report only the entries of shows with a trakt id as sent`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        val sentEntry = watchedEntry(Instant.parse("2026-04-25T20:00:00Z"))
        val skippedEntry = sentEntry.copy(showId = UNLINKED_TMDB_ID)
        val entries = listOf(sentEntry, skippedEntry)

        dataSource.addEpisodeEntries(entries) shouldBe listOf(sentEntry)
        dataSource.removeEpisodeEntries(entries) shouldBe listOf(sentEntry)
    }

    @Test
    fun `should report no entries as sent given the login has expired when entries are added`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        fakeHistory.setAddResponse(ApiResponse.Unauthenticated)

        dataSource.addEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z")))).shouldBeEmpty()
    }

    @Test
    fun `should report no entries as sent given the login has expired when entries are removed`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)
        fakeHistory.setRemoveResponse(ApiResponse.Unauthenticated)

        dataSource.removeEpisodeEntries(listOf(watchedEntry(Instant.parse("2026-04-25T20:00:00Z")))).shouldBeEmpty()
    }

    @Test
    fun `should send only the shows that have a trakt id given entries span both kinds`() = runTest {
        followShow(tmdbId = TMDB_ID, traktId = TRAKT_ID)

        dataSource.addEpisodeEntries(
            listOf(
                watchedEntry(Instant.parse("2026-04-25T20:00:00Z")),
                watchedEntry(Instant.parse("2026-04-25T21:00:00Z")).copy(showId = UNLINKED_TMDB_ID),
            ),
        )

        fakeHistory.lastAddedItems!!.shows!!.map { it.ids.traktId } shouldBe listOf(TRAKT_ID)
    }

    @Test
    fun `should read back as the unknown sentinel given a pulled timestamp sits at the epoch`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(SHOW_WITH_EPOCH_WATCHED_AT)))

        val episode = dataSource.getAllWatchedShows(page = 1, limit = 100).shows.single().episodes.single()

        episode.watchedAt shouldBe WatchedDate.UNKNOWN
    }

    @Test
    fun `should keep the pulled timestamp given a watch predates the year 2000`() = runTest {
        fakeSync.setWatchedShows(ApiResponse.Success(listOf(SHOW_WATCHED_IN_1999)))

        val episode = dataSource.getAllWatchedShows(page = 1, limit = 100).shows.single().episodes.single()

        episode.watchedAt shouldBe Instant.parse("1999-06-15T20:00:00.000Z")
    }

    private fun followShow(tmdbId: Long, traktId: Long?) {
        followedShowsDao.upsert(
            FollowedShowEntry(showId = tmdbId, tmdbId = tmdbId, traktId = traktId, followedAt = Instant.parse("2026-04-01T00:00:00Z")),
        )
    }

    private fun watchedEntry(watchedAt: Instant) = WatchedEpisodeEntry(
        showId = TMDB_ID,
        episodeId = null,
        seasonNumber = 1L,
        episodeNumber = 1L,
        watchedAt = watchedAt,
        pendingAction = PendingAction.NOTHING,
    )
}

private const val TMDB_ID = 1396L
private const val TRAKT_ID = 1388L
private const val UNLINKED_TMDB_ID = 4242L

private val BREAKING_BAD = TraktWatchedShowResponse(
    plays = 56,
    lastWatchedAt = "2026-04-26T22:15:42.000Z",
    lastUpdatedAt = "2026-04-26T22:15:42.000Z",
    show = TraktShowResponse(
        title = "Breaking Bad",
        year = 2008,
        ids = ShowIds(trakt = 1388, tmdb = 1396, slug = "breaking-bad", imdb = "tt0903747", tvdb = 81189),
    ),
    seasons = listOf(
        TraktWatchedSeasonResponse(
            number = 1,
            episodes = listOf(
                TraktWatchedEpisodeResponse(number = 1, plays = 1, lastWatchedAt = "2026-04-25T20:00:00.000Z"),
                TraktWatchedEpisodeResponse(number = 2, plays = 1, lastWatchedAt = "2026-04-26T22:15:42.000Z"),
            ),
        ),
    ),
)

private val SHOW_WITH_NULL_WATCHED_AT = TraktWatchedShowResponse(
    plays = 1,
    show = TraktShowResponse(
        title = "No Timestamp Show",
        ids = ShowIds(trakt = 99, tmdb = 42),
    ),
    seasons = listOf(
        TraktWatchedSeasonResponse(
            number = 1,
            episodes = listOf(TraktWatchedEpisodeResponse(number = 1, plays = 1, lastWatchedAt = null)),
        ),
    ),
)

private val SHOW_WITH_EPOCH_WATCHED_AT = TraktWatchedShowResponse(
    plays = 1,
    show = TraktShowResponse(
        title = "Undated Show",
        ids = ShowIds(trakt = 77, tmdb = 88),
    ),
    seasons = listOf(
        TraktWatchedSeasonResponse(
            number = 1,
            episodes = listOf(
                TraktWatchedEpisodeResponse(number = 1, plays = 1, lastWatchedAt = "1970-01-01T00:00:00.000Z"),
            ),
        ),
    ),
)

private val SHOW_WATCHED_IN_1999 = TraktWatchedShowResponse(
    plays = 1,
    show = TraktShowResponse(
        title = "Old Show",
        ids = ShowIds(trakt = 78, tmdb = 89),
    ),
    seasons = listOf(
        TraktWatchedSeasonResponse(
            number = 1,
            episodes = listOf(
                TraktWatchedEpisodeResponse(number = 1, plays = 1, lastWatchedAt = "1999-06-15T20:00:00.000Z"),
            ),
        ),
    ),
)

private val SHOW_WITHOUT_SEASONS = TraktWatchedShowResponse(
    plays = 1,
    show = TraktShowResponse(
        title = "No Seasons Show",
        ids = ShowIds(trakt = 100, tmdb = 200),
    ),
    seasons = null,
)

private val SHOW_WITHOUT_TMDB_ID = TraktWatchedShowResponse(
    plays = 1,
    show = TraktShowResponse(
        title = "No TMDB Show",
        ids = ShowIds(trakt = 101),
    ),
    seasons = null,
)
