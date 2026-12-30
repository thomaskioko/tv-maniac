package com.thomaskioko.tvmaniac.episodes.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.EpisodeId
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeDao
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeEntry
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncOperation
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedEpisodeRuntime
import com.thomaskioko.tvmaniac.episodes.api.model.WatchedShowComposition
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_0_EPISODE_COUNT
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_0_ID
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_0_NUMBER
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_1_EPISODE_COUNT
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_1_ID
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_1_NUMBER
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_2_EPISODE_COUNT
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_2_ID
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.SEASON_2_NUMBER
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.TEST_SHOW_ID
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.TEST_SHOW_NAME
import com.thomaskioko.tvmaniac.episodes.implementation.MockData.TEST_SHOW_OVERVIEW
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultWatchedEpisodeDao
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private const val OTHER_SHOW_TMDB_ID = 4242L

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultWatchedEpisodeDaoTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val fakeDateTimeProvider = FakeDateTimeProvider()

    private lateinit var watchedEpisodeDao: WatchedEpisodeDao
    private var testShowId: Id<ShowId> = Id(0L)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        watchedEpisodeDao = DefaultWatchedEpisodeDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = coroutineDispatcher,
            dateTimeProvider = fakeDateTimeProvider,
        )

        insertTestData()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should count all unwatched episodes in previous seasons`() = runTest {
        val count = watchedEpisodeDao.getUnwatchedEpisodeCountInPreviousSeasons(
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_2_NUMBER,
            includeSpecials = false,
        )

        count shouldBe SEASON_1_EPISODE_COUNT.toLong()
    }

    @Test
    fun `should return one row per show with the furthest watched episode and show metadata`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(EARLIER_FOLLOW)
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 102L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 2L,
            includeSpecials = false,
        )

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            val items = awaitItem()
            items shouldHaveSize 1

            items[0].showTitle shouldBe TEST_SHOW_NAME
            items[0].episodeNumber shouldBe 2L
            items[0].episodeTitle shouldBe "Episode 2"
            items[0].watchedAt shouldBe NOW
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return the episode id given the recently watched episode is saved`() = runTest {
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 102L, SEASON_1_NUMBER, 2L, includeSpecials = false)

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            awaitItem().single().episodeId shouldBe 102L
        }
    }

    @Test
    fun `should return no episode id given the recently watched episode is not saved`() = runTest {
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 88888L, SEASON_1_NUMBER, 99L, includeSpecials = false)

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            val item = awaitItem().single()
            item.episodeNumber shouldBe 99L
            item.episodeId shouldBe null
        }
    }

    @Test
    fun `should return no episode id given only another season and another show have that episode number`() = runTest {
        addShowWithoutGenres(NEW_SHOW_TMDB_ID)
        val otherShowId = showIdForTraktId(NEW_SHOW_TMDB_ID)
        database.seasonsQueries.upsert(
            id = Id(NEW_SEASON_ID),
            show_id = otherShowId,
            season_number = UNSAVED_SEASON_NUMBER,
            title = "Season 3",
            overview = "Third season",
            episode_count = 1L,
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(NEW_EPISODE_ID),
            season_id = Id(NEW_SEASON_ID),
            show_id = otherShowId,
            title = "Episode 1",
            overview = "Episode 1 overview",
            episode_number = 1L,
            runtime = 45L,
            image_url = null,
            ratings = 8.0,
            vote_count = 10L,
            first_aired = null,
        )
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 88888L, UNSAVED_SEASON_NUMBER, 1L, includeSpecials = false)

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            awaitItem().single().episodeId shouldBe null
        }
    }

    @Test
    fun `should keep the latest episode per show even when an earlier episode is watched more recently`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(1_000L)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 102L, SEASON_1_NUMBER, 2L, includeSpecials = false)
        fakeDateTimeProvider.setCurrentTimeMillis(2_000L)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 101L, SEASON_1_NUMBER, 1L, includeSpecials = false)

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].episodeNumber shouldBe 2L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should respect the limit for recently watched episodes`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(1_000L)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 101L, SEASON_1_NUMBER, 1L, includeSpecials = false)
        fakeDateTimeProvider.setCurrentTimeMillis(2_000L)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 102L, SEASON_1_NUMBER, 2L, includeSpecials = false)

        watchedEpisodeDao.observeRecentlyWatched(limit = 1).test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].episodeNumber shouldBe 2L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should exclude soft-deleted episodes from recently watched`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(1_000L)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 101L, SEASON_1_NUMBER, 1L, includeSpecials = false)
        database.watchedEpisodesQueries.markAsWatched(
            show_id = testShowId,
            episode_id = Id<EpisodeId>(102L),
            season_number = SEASON_1_NUMBER,
            episode_number = 2L,
            watched_at = 2_000L,
            pending_action = "SYNCED_DELETE",
        )

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].episodeNumber shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should emit empty recently watched when nothing is watched`() = runTest {
        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            awaitItem().shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return all seasons watch progress with correct counts`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 102L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 2L,
            includeSpecials = false,
        )
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 103L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 3L,
            includeSpecials = false,
        )
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 201L,
            seasonNumber = SEASON_2_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        watchedEpisodeDao.observeAllSeasonsWatchProgress(TEST_SHOW_ID).test {
            val progress = awaitItem()
            progress shouldHaveSize 2

            val season1Progress = progress.first { it.seasonNumber == SEASON_1_NUMBER }
            season1Progress.watchedCount shouldBe 3
            season1Progress.totalCount shouldBe SEASON_1_EPISODE_COUNT
            season1Progress.progressPercentage shouldBe (3f / SEASON_1_EPISODE_COUNT)

            val season2Progress = progress.first { it.seasonNumber == SEASON_2_NUMBER }
            season2Progress.watchedCount shouldBe 1
            season2Progress.totalCount shouldBe SEASON_2_EPISODE_COUNT
            season2Progress.progressPercentage shouldBe (1f / SEASON_2_EPISODE_COUNT)
        }
    }

    @Test
    fun `should return zero watched count when no episodes watched`() = runTest {
        watchedEpisodeDao.observeAllSeasonsWatchProgress(TEST_SHOW_ID).test {
            val progress = awaitItem()
            progress shouldHaveSize 2

            val season1Progress = progress.first { it.seasonNumber == SEASON_1_NUMBER }
            season1Progress.watchedCount shouldBe 0
            season1Progress.totalCount shouldBe SEASON_1_EPISODE_COUNT
            season1Progress.progressPercentage shouldBe 0f

            val season2Progress = progress.first { it.seasonNumber == SEASON_2_NUMBER }
            season2Progress.watchedCount shouldBe 0
            season2Progress.totalCount shouldBe SEASON_2_EPISODE_COUNT
            season2Progress.progressPercentage shouldBe 0f
        }
    }

    @Test
    fun `should show empty season progress given the show is not saved`() = runTest {
        watchedEpisodeDao.observeAllSeasonsWatchProgress(999L).test {
            val progress = awaitItem()
            progress.shouldBeEmpty()
            expectNoEvents()
        }
    }

    @Test
    fun `should return full progress when all episodes watched`() = runTest {
        repeat(SEASON_1_EPISODE_COUNT) { episodeIndex ->
            val episodeNumber = episodeIndex + 1
            val episodeId = 100L + episodeNumber
            watchedEpisodeDao.markAsWatched(
                showId = TEST_SHOW_ID,
                episodeId = episodeId,
                seasonNumber = SEASON_1_NUMBER,
                episodeNumber = episodeNumber.toLong(),
                includeSpecials = false,
            )
        }

        watchedEpisodeDao.observeAllSeasonsWatchProgress(TEST_SHOW_ID).test {
            val progress = awaitItem()
            val season1Progress = progress.first { it.seasonNumber == SEASON_1_NUMBER }
            season1Progress.watchedCount shouldBe SEASON_1_EPISODE_COUNT
            season1Progress.totalCount shouldBe SEASON_1_EPISODE_COUNT
            season1Progress.progressPercentage shouldBe 1f
        }
    }

    @Test
    fun `should update progress when episode is marked as watched`() = runTest {
        watchedEpisodeDao.observeAllSeasonsWatchProgress(TEST_SHOW_ID).test {
            val initialProgress = awaitItem()
            initialProgress.first { it.seasonNumber == SEASON_1_NUMBER }.watchedCount shouldBe 0

            watchedEpisodeDao.markAsWatched(
                showId = TEST_SHOW_ID,
                episodeId = 101L,
                seasonNumber = SEASON_1_NUMBER,
                episodeNumber = 1L,
                includeSpecials = false,
            )

            val updatedProgress = awaitItem()
            updatedProgress.first { it.seasonNumber == SEASON_1_NUMBER }.watchedCount shouldBe 1
        }
    }

    @Test
    fun `should use the season episode count for total given episode rows are not synced`() = runTest {
        val importedShowId = 5500L
        database.tvShowQueries.upsert(
            tmdb_id = Id(importedShowId),
            name = "Imported Show",
            overview = "Seasons synced from a provider, episodes never opened in-app",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Reality"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/p.jpg",
            backdrop_path = "/b.jpg",
        )
        val resolvedShowId = showIdForTraktId(importedShowId)
        database.seasonsQueries.upsert(
            id = Id(5501L),
            show_id = resolvedShowId,
            season_number = 1L,
            title = "Season 1",
            overview = null,
            episode_count = 12L,
            image_url = null,
        )

        watchedEpisodeDao.markAsWatched(
            showId = importedShowId,
            episodeId = 1L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        watchedEpisodeDao.markAsWatched(
            showId = importedShowId,
            episodeId = 2L,
            seasonNumber = 1L,
            episodeNumber = 2L,
            includeSpecials = false,
        )

        watchedEpisodeDao.observeAllSeasonsWatchProgress(importedShowId).test {
            val progress = awaitItem()
            val season1 = progress.first { it.seasonNumber == 1L }
            season1.watchedCount shouldBe 2
            season1.totalCount shouldBe 12
            season1.progressPercentage shouldBe (2f / 12f)
        }
    }

    @Test
    fun `should attribute watched markers to the linked episode season given the raw season number differs`() = runTest {
        val showId = 7000L
        database.tvShowQueries.upsert(
            tmdb_id = Id(showId),
            name = "Linked Show",
            overview = "Marker linked to the correct episode but carrying a mismatched season number",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Reality"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/p.jpg",
            backdrop_path = "/b.jpg",
        )
        val resolvedShowId = showIdForTraktId(showId)
        database.seasonsQueries.upsert(
            id = Id(7003L),
            show_id = resolvedShowId,
            season_number = 3L,
            title = "Season 3",
            overview = null,
            episode_count = 10L,
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(70035L),
            season_id = Id(7003L),
            show_id = resolvedShowId,
            title = "Episode 5",
            overview = "",
            runtime = null,
            vote_count = 100L,
            ratings = 8.0,
            episode_number = 5L,
            image_url = null,
            first_aired = null,
        )
        database.watchedEpisodesQueries.upsert(
            show_id = resolvedShowId,
            episode_id = Id(70035L),
            season_number = 99L,
            episode_number = 5L,
            watched_at = 1000L,
            pending_action = "NOTHING",
        )

        watchedEpisodeDao.observeAllSeasonsWatchProgress(showId).test {
            val progress = awaitItem()
            val season3 = progress.first { it.seasonNumber == 3L }
            season3.watchedCount shouldBe 1
            season3.totalCount shouldBe 10
            season3.progressPercentage shouldBe (1f / 10f)
        }
    }

    @Test
    fun `should batch upsert multiple episodes in single transaction`() = runTest {
        val now = Clock.System.now()
        val entries = (1..5).map { episodeNumber ->
            WatchedEpisodeEntry(
                id = 0,
                showId = TEST_SHOW_ID,
                episodeId = (100L + episodeNumber),
                seasonNumber = SEASON_1_NUMBER,
                episodeNumber = episodeNumber.toLong(),
                watchedAt = now,
                traktId = (1000L + episodeNumber),
            )
        }

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = entries,
            includeSpecials = false,
        )

        watchedEpisodeDao.observeWatchedEpisodes(TEST_SHOW_ID).test {
            val watchedEpisodes = awaitItem()
            watchedEpisodes shouldHaveSize 5
        }

        watchedEpisodeDao.observeSeasonWatchProgress(TEST_SHOW_ID, SEASON_1_NUMBER).test {
            val progress = awaitItem()
            progress.watchedCount shouldBe 5
            progress.totalCount shouldBe SEASON_1_EPISODE_COUNT
        }
    }

    @Test
    fun `should handle empty batch upsert gracefully`() = runTest {
        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = emptyList(),
            includeSpecials = false,
        )

        watchedEpisodeDao.observeWatchedEpisodes(TEST_SHOW_ID).test {
            val watchedEpisodes = awaitItem()
            watchedEpisodes.shouldBeEmpty()
        }
    }

    @Test
    fun `should keep the remote id and queue an update given a watched date is changed`() = runTest {
        val syncedAt = LocalDate(2024, 6, 1).toEpochMillis()
        addSyncedWatch(episodeNumber = 1L, watchedAt = syncedAt, syncedAt = syncedAt)
        val updatedAt = LocalDate(2024, 3, 15).toEpochMillis()

        watchedEpisodeDao.updateWatchedDate(
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = updatedAt,
        )

        val row = readWatchedRow(episodeNumber = 1L)
        row.watched_at shouldBe updatedAt
        row.pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
        row.trakt_id shouldBe 9001L
        row.synced_at shouldBe syncedAt
    }

    @Test
    fun `should keep an outstanding update given the provider re-reports the episode`() = runTest {
        val syncedAt = LocalDate(2024, 6, 1).toEpochMillis()
        addSyncedWatch(episodeNumber = 1L, watchedAt = syncedAt, syncedAt = syncedAt)
        val updatedAt = LocalDate(2024, 3, 15).toEpochMillis()
        watchedEpisodeDao.updateWatchedDate(
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = updatedAt,
        )

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = TEST_SHOW_ID,
                    episodeId = 101L,
                    seasonNumber = SEASON_1_NUMBER,
                    episodeNumber = 1L,
                    watchedAt = kotlin.time.Instant.fromEpochMilliseconds(syncedAt),
                    traktId = 9001L,
                ),
            ),
            includeSpecials = false,
        )

        val row = readWatchedRow(episodeNumber = 1L)
        row.watched_at shouldBe updatedAt
        row.pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
    }

    @Test
    fun `should keep an outstanding update given the provider stops reporting the episode`() = runTest {
        val syncedAt = LocalDate(2024, 6, 1).toEpochMillis()
        addSyncedWatch(episodeNumber = 1L, watchedAt = syncedAt, syncedAt = syncedAt)
        val updatedAt = LocalDate(2024, 3, 15).toEpochMillis()
        watchedEpisodeDao.updateWatchedDate(
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = updatedAt,
        )

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = TEST_SHOW_ID,
                    episodeId = 102L,
                    seasonNumber = SEASON_1_NUMBER,
                    episodeNumber = 2L,
                    watchedAt = kotlin.time.Instant.fromEpochMilliseconds(syncedAt),
                    traktId = 9002L,
                ),
            ),
            includeSpecials = false,
        )

        val row = readWatchedRow(episodeNumber = 1L)
        row.watched_at shouldBe updatedAt
        row.pending_action shouldBe WatchedEpisodeSyncOperation.UPDATE.value
    }

    @Test
    fun `should keep a legacy SYNCED_DELETE row hidden when the provider re-reports the episode`() = runTest {
        val syncedAt = LocalDate(2024, 6, 1).toEpochMillis()
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = testShowId,
            episode_id = Id(101L),
            season_number = SEASON_1_NUMBER,
            episode_number = 1L,
            watched_at = syncedAt,
            trakt_id = 9001L,
            synced_at = syncedAt,
            pending_action = "SYNCED_DELETE",
        )

        val newerWatchedAt = kotlin.time.Instant.fromEpochMilliseconds(syncedAt + 86_400_000L)
        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = TEST_SHOW_ID,
                    episodeId = 101L,
                    seasonNumber = SEASON_1_NUMBER,
                    episodeNumber = 1L,
                    watchedAt = newerWatchedAt,
                    traktId = 9001L,
                ),
            ),
            includeSpecials = false,
        )

        watchedEpisodeDao.observeShowWatchProgress(TEST_SHOW_ID).test {
            val progress = awaitItem()
            progress.watchedCount shouldBe 0
        }
    }

    @Test
    fun `should preserve pending UPLOAD action when Trakt sync upserts the same episode`() = runTest {
        val now = LocalDate(2024, 6, 1).toEpochMillis()
        database.watchedEpisodesQueries.markAsWatched(
            show_id = testShowId,
            episode_id = Id(101L),
            season_number = SEASON_1_NUMBER,
            episode_number = 1L,
            watched_at = now,
            pending_action = "UPLOAD",
        )

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = TEST_SHOW_ID,
                    episodeId = 101L,
                    seasonNumber = SEASON_1_NUMBER,
                    episodeNumber = 1L,
                    watchedAt = Clock.System.now(),
                    traktId = 9001L,
                ),
            ),
            includeSpecials = false,
        )

        val row = database.watchedEpisodesQueries
            .getWatchedEpisodes(testShowId)
            .executeAsList()
            .first { it.season_number == SEASON_1_NUMBER && it.episode_number == 1L }
        row.pending_action shouldBe "UPLOAD"
    }

    @Test
    fun `should skip upsertBatchFromTrakt given show is missing from tvshow`() = runTest {
        val unknownShowId = 7777L
        val entry = WatchedEpisodeEntry(
            id = 0,
            showId = unknownShowId,
            episodeId = null,
            seasonNumber = 1L,
            episodeNumber = 1L,
            watchedAt = Clock.System.now(),
            traktId = 8001L,
        )

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = unknownShowId,
            entries = listOf(entry),
            includeSpecials = false,
        )

        database.watchedEpisodesQueries
            .getWatchedEpisodes(Id(unknownShowId))
            .executeAsList()
            .shouldBeEmpty()
    }

    @Test
    fun `should mark episode as watched without local episode data given UpNext context`() = runTest {
        val showId = 9999L
        val nonExistentEpisodeId = 88888L
        val seasonNumber = 1L
        val episodeNumber = 5L

        database.tvShowQueries.upsert(
            tmdb_id = Id(showId),
            name = "UpNext Test Show",
            overview = "A show where episode details haven't been synced",
            language = "en",
            year = "2024",
            ratings = 7.5,
            vote_count = 50,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test.jpg",
            backdrop_path = "/backdrop.jpg",
        )

        val resolvedShowId = showIdForTraktId(showId)
        database.seasonsQueries.upsert(
            id = Id(9001L),
            show_id = resolvedShowId,
            season_number = seasonNumber,
            title = "Season 1",
            overview = "First season",
            episode_count = 10L,
            image_url = "/season1.jpg",
        )

        watchedEpisodeDao.markAsWatched(
            showId = showId,
            episodeId = nonExistentEpisodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = false,
        )

        watchedEpisodeDao.observeWatchedEpisodes(showId).test {
            val watchedEpisodes = awaitItem()
            watchedEpisodes shouldHaveSize 1
            watchedEpisodes.first().season_number shouldBe seasonNumber
            watchedEpisodes.first().episode_number shouldBe episodeNumber
        }
    }

    @Test
    fun `should keep the watched count given it exceeds the season episode count`() = runTest {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(900L),
            name = "Understated Show",
            overview = "overview",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/p.jpg",
            backdrop_path = "/b.jpg",
        )
        val show900Id = showIdForTraktId(900L)
        database.seasonsQueries.upsert(
            id = Id(990L),
            show_id = show900Id,
            season_number = 1L,
            title = "Season 1",
            overview = null,
            episode_count = 0L,
            image_url = null,
        )
        database.watchedEpisodesQueries.markAsWatched(
            show_id = show900Id,
            episode_id = null,
            season_number = 1L,
            episode_number = 1L,
            watched_at = 1L,
            pending_action = "UPLOAD",
        )

        watchedEpisodeDao.observeShowWatchProgress(900L).test {
            val progress = awaitItem()
            progress.watchedCount shouldBe 1
        }
    }

    @Test
    fun `should exclude specials given a special episode is watched`() = runTest {
        database.watchedEpisodesQueries.markAsWatched(
            show_id = testShowId,
            episode_id = null,
            season_number = SEASON_1_NUMBER,
            episode_number = 1L,
            watched_at = 1L,
            pending_action = "UPLOAD",
        )
        database.watchedEpisodesQueries.markAsWatched(
            show_id = testShowId,
            episode_id = null,
            season_number = 0L,
            episode_number = 1L,
            watched_at = 1L,
            pending_action = "UPLOAD",
        )

        watchedEpisodeDao.observeShowWatchProgress(TEST_SHOW_ID).test {
            val progress = awaitItem()
            progress.watchedCount shouldBe 1
            progress.totalCount shouldBe (SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT)
        }
    }

    @Test
    fun `should keep watched episodes given an episode row is re-upserted during metadata sync`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        database.episodesQueries.upsert(
            id = Id(101L),
            season_id = Id(SEASON_1_ID),
            show_id = testShowId,
            title = "Episode 1 (refreshed)",
            overview = "Refreshed overview",
            episode_number = 1L,
            runtime = 45L,
            image_url = "/episode1.jpg",
            ratings = 8.5,
            vote_count = 50L,
            first_aired = LocalDate(2023, 1, 1).toEpochMillis(),
        )

        watchedEpisodeDao.observeShowWatchProgress(TEST_SHOW_ID).test {
            awaitItem().watchedCount shouldBe 1
        }
    }

    @Test
    fun `should not follow the show given an episode is marked watched`() = runTest {
        val unfollowedShowId = 5500L
        database.tvShowQueries.upsert(
            tmdb_id = Id(unfollowedShowId),
            name = "Watched But Not Followed",
            overview = "Watched locally without being added to the watchlist",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/p.jpg",
            backdrop_path = "/b.jpg",
        )
        val resolvedShowId = showIdForTraktId(unfollowedShowId)
        database.seasonsQueries.upsert(
            id = Id(5501L),
            show_id = resolvedShowId,
            season_number = 1L,
            title = "Season 1",
            overview = null,
            episode_count = 10L,
            image_url = null,
        )

        watchedEpisodeDao.markAsWatched(
            showId = unfollowedShowId,
            episodeId = 1L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        database.followedShowsQueries.isShowFollowed(resolvedShowId).executeAsOne() shouldBe false

        watchedEpisodeDao.observeWatchedEpisodes(unfollowedShowId).test {
            awaitItem() shouldHaveSize 1
        }
    }

    @Test
    fun `should not follow the show given watched history is merged from a provider`() = runTest {
        val unfollowedShowId = 5500L
        database.tvShowQueries.upsert(
            tmdb_id = Id(unfollowedShowId),
            name = "Remote Watched Not Followed",
            overview = "Watched history synced from a provider without a watchlist entry",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/p.jpg",
            backdrop_path = "/b.jpg",
        )
        val resolvedShowId = showIdForTraktId(unfollowedShowId)

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = unfollowedShowId,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = unfollowedShowId,
                    episodeId = null,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                    watchedAt = Clock.System.now(),
                    traktId = 9100L,
                ),
            ),
            includeSpecials = false,
        )

        database.followedShowsQueries.isShowFollowed(resolvedShowId).executeAsOne() shouldBe false

        watchedEpisodeDao.observeWatchedEpisodes(unfollowedShowId).test {
            awaitItem() shouldHaveSize 1
        }
    }

    @Test
    fun `should have watched episodes given only a special is watched and its season is not stored`() = runTest {
        watchedEpisodeDao.hasWatchedEpisodes(TEST_SHOW_ID) shouldBe false

        watchedEpisodeDao.upsertBatchFromTrakt(
            showId = TEST_SHOW_ID,
            entries = listOf(
                WatchedEpisodeEntry(
                    id = 0,
                    showId = TEST_SHOW_ID,
                    episodeId = null,
                    seasonNumber = 0L,
                    episodeNumber = 1L,
                    watchedAt = Clock.System.now(),
                    traktId = 9200L,
                ),
            ),
            includeSpecials = false,
        )

        watchedEpisodeDao.hasWatchedEpisodes(TEST_SHOW_ID) shouldBe true
    }

    @Test
    fun `should not have watched episodes given the watched episode is waiting for deletion`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        val watchedId = database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList().single().watched_id

        watchedEpisodeDao.updatePendingAction(watchedId, WatchedEpisodeSyncOperation.DELETE)

        watchedEpisodeDao.hasWatchedEpisodes(TEST_SHOW_ID) shouldBe false
    }

    @Test
    fun `should return watched shows whose genres are unknown`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        watchedEpisodeDao.getWatchedShowsMissingGenres().shouldBeEmpty()

        clearGenres()

        watchedEpisodeDao.getWatchedShowsMissingGenres() shouldBe listOf(TEST_SHOW_ID)
    }

    @Test
    fun `should leave out a dropped show given its genres are unknown`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        clearGenres()
        unfollowTestShow()
        dropTestShow(pendingAction = "UPLOAD")

        watchedEpisodeDao.getWatchedShowsMissingGenres().shouldBeEmpty()
    }

    @Test
    fun `should return a dropped show given the user follows it again`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        clearGenres()
        unfollowTestShow()
        dropTestShow(pendingAction = "UPLOAD")
        followTestShow(followedAt = 1_000L)

        watchedEpisodeDao.getWatchedShowsMissingGenres() shouldBe listOf(TEST_SHOW_ID)
    }

    @Test
    fun `should return a show given its dropped row waits for delete`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )
        clearGenres()
        unfollowTestShow()
        dropTestShow(pendingAction = "DELETE")

        watchedEpisodeDao.getWatchedShowsMissingGenres() shouldBe listOf(TEST_SHOW_ID)
    }

    @Test
    fun `should return the tmdb id given it differs from the local row id`() = runTest {
        addShowWithoutGenres(tmdbId = OTHER_SHOW_TMDB_ID)
        watchedEpisodeDao.markAsWatched(
            showId = OTHER_SHOW_TMDB_ID,
            episodeId = 501L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
        )

        watchedEpisodeDao.getWatchedShowsMissingGenres() shouldBe listOf(OTHER_SHOW_TMDB_ID)
    }

    @Test
    fun `should not return shows with no watched episodes`() = runTest {
        clearGenres()

        watchedEpisodeDao.getWatchedShowsMissingGenres().shouldBeEmpty()
    }

    @Test
    fun `should stamp the air date plus runtime given the release date is asked for`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            useReleaseDate = true,
        )

        watchedAtFor(episodeNumber = 1L) shouldBe LocalDate(2023, 1, 1).toEpochMillis() + EPISODE_RUNTIME_MILLIS
    }

    @Test
    fun `should stamp the current time given the episode has no air date`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)
        clearFirstAired()

        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            useReleaseDate = true,
        )

        watchedAtFor(episodeNumber = 1L) shouldBe NOW
    }

    @Test
    fun `should add no minutes to the air date given the episode runtime is zero`() = runTest {
        setFirstEpisodeRuntime(runtime = 0L)

        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            useReleaseDate = true,
        )

        watchedAtFor(episodeNumber = 1L) shouldBe LocalDate(2023, 1, 1).toEpochMillis()
    }

    @Test
    fun `should stamp the chosen time given one is passed`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = CHOSEN_TIME,
        )

        watchedAtFor(episodeNumber = 1L) shouldBe CHOSEN_TIME
    }

    @Test
    fun `should report no watched time given the mark has an unknown date`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = WatchedDate.UNKNOWN_MILLIS,
        )

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].watchedAt shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should keep a show above an older one in the library given its only mark has an unknown date`() = runTest {
        insertShowMetadata()
        followTestShow(followedAt = LATER_FOLLOW)
        followOtherShow(followedAt = EARLIER_FOLLOW)

        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = WatchedDate.UNKNOWN_MILLIS,
        )

        libraryOrder() shouldBe listOf(TEST_SHOW_ID, OTHER_SHOW_TMDB_ID)
    }

    @Test
    fun `should move a show up the library given its mark carries a date`() = runTest {
        insertShowMetadata()
        followTestShow(followedAt = EARLIER_FOLLOW)
        followOtherShow(followedAt = LATER_FOLLOW)

        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = CHOSEN_TIME,
        )

        libraryOrder() shouldBe listOf(TEST_SHOW_ID, OTHER_SHOW_TMDB_ID)
    }

    @Test
    fun `should mark every unwatched episode across all seasons given the whole show is marked`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        watchedEpisodeDao.markSeasonAndPreviousAsWatched(
            showId = TEST_SHOW_ID,
            seasonNumber = EpisodeRepository.ALL_SEASONS,
            includeSpecials = false,
        )

        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList() shouldHaveSize
            SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT
    }

    @Test
    fun `should count an episode that airs later given a watch is saved after it airs`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(LocalDate(2023, 2, 19).toEpochMillis())

        observeEpisodesToMark(TEST_SHOW_ID).test {
            awaitItem() shouldBe SEASON_1_EPISODE_COUNT.toLong()

            fakeDateTimeProvider.setCurrentTimeMillis(NOW)
            markWatchedRow(episodeNumber = 1L, watchedAt = NOW)

            awaitItem() shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT - 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not show the season as watched given an episode airs before the last aired one is marked`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(FIRST_EPISODE_AIRED)

        watchedEpisodeDao.observeSeasonWatchProgress(TEST_SHOW_ID, SEASON_1_NUMBER).test {
            awaitItem().totalCount shouldBe 1

            fakeDateTimeProvider.setCurrentTimeMillis(SECOND_EPISODE_AIRED)
            markWatchedRow(episodeNumber = 1L, watchedAt = SECOND_EPISODE_AIRED)

            val progress = awaitItem()
            progress.watchedCount shouldBe 1
            progress.totalCount shouldBe 2
            progress.isSeasonWatched shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should add an episode to the season progress given an episode is saved after it airs`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(FIRST_EPISODE_AIRED)

        watchedEpisodeDao.observeSeasonWatchProgress(TEST_SHOW_ID, SEASON_1_NUMBER).test {
            awaitItem().totalCount shouldBe 1

            fakeDateTimeProvider.setCurrentTimeMillis(SECOND_EPISODE_AIRED)
            database.episodesQueries.updateFirstAired(
                firstAired = LocalDate(2023, 1, 2).toEpochMillis(),
                showId = testShowId,
                seasonNumber = SEASON_1_NUMBER,
                episodeNumber = 2L,
            )

            awaitItem().totalCount shouldBe 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should count the episodes given the show is stored after the count is observed`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        observeEpisodesToMark(NEW_SHOW_TMDB_ID).test {
            awaitItem() shouldBe 0L

            addShow(NEW_SHOW_TMDB_ID, year = "2023-01-01", genres = null)
            addAiredEpisode(showTmdbId = NEW_SHOW_TMDB_ID)

            awaitItem() shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should keep the original date given an already watched episode is inside a whole show mark`() = runTest {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = 101L,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = CHOSEN_TIME,
        )
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        watchedEpisodeDao.markSeasonAndPreviousAsWatched(
            showId = TEST_SHOW_ID,
            seasonNumber = EpisodeRepository.ALL_SEASONS,
            includeSpecials = false,
        )

        watchedAtFor(episodeNumber = 1L) shouldBe CHOSEN_TIME
    }

    @Test
    fun `should count an undated watch in the totals given it is left out of the charts`() = runTest {
        setShowRuntime(45L)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 2L, watchedAt = WatchedDate.UNKNOWN_MILLIS)

        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem() shouldBe listOf(
                WatchedEpisodeRuntime(watchedAt = WatchedDate.UNKNOWN_MILLIS, runtimeMinutes = 45L),
                WatchedEpisodeRuntime(watchedAt = NOW, runtimeMinutes = 45L),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should sum runtime from the show when the episode has none`() = runTest {
        setShowRuntime(45L)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 2L, watchedAt = NOW)

        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem().map { it.runtimeMinutes } shouldBe listOf(45L, 45L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should prefer episode runtime over show runtime`() = runTest {
        setShowRuntime(30L)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW, episodeId = 101L)

        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem().map { it.runtimeMinutes } shouldBe listOf(45L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should report zero runtime when neither episode nor show has one`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem() shouldBe listOf(WatchedEpisodeRuntime(watchedAt = NOW, runtimeMinutes = null))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should rank shows by watched episode count`() = runTest {
        addShowWithoutGenres(OTHER_SHOW_TMDB_ID)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW, showId = showIdForTraktId(OTHER_SHOW_TMDB_ID))
        markWatchedRow(episodeNumber = 2L, watchedAt = NOW, showId = showIdForTraktId(OTHER_SHOW_TMDB_ID))

        watchedEpisodeDao.observeMostWatchedShows(limit = 10).test {
            val shows = awaitItem()
            shows.map { it.showId } shouldBe listOf(OTHER_SHOW_TMDB_ID, TEST_SHOW_ID)
            shows.first().episodeCount shouldBe 2L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should leave out a show that is not watched`() = runTest {
        addShowWithoutGenres(OTHER_SHOW_TMDB_ID)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.observeWatchedShowComposition().test {
            awaitItem() shouldBe listOf(WatchedShowComposition(year = "2023-01-01", genres = listOf("Drama", "Action")))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return every watch oldest first given watches were written out of order`() = runTest {
        setShowRuntime(30L)
        markWatchedRow(episodeNumber = 1L, watchedAt = LocalDate(2026, 8, 3).toEpochMillis())
        markWatchedRow(episodeNumber = 2L, watchedAt = LocalDate(2024, 3, 9).toEpochMillis())
        markWatchedRow(episodeNumber = 3L, watchedAt = LocalDate(2026, 1, 5).toEpochMillis())

        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem() shouldBe listOf(
                WatchedEpisodeRuntime(watchedAt = LocalDate(2024, 3, 9).toEpochMillis(), runtimeMinutes = 30L),
                WatchedEpisodeRuntime(watchedAt = LocalDate(2026, 1, 5).toEpochMillis(), runtimeMinutes = 30L),
                WatchedEpisodeRuntime(watchedAt = LocalDate(2026, 8, 3).toEpochMillis(), runtimeMinutes = 30L),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should emit empty lists given nothing has been watched`() = runTest {
        watchedEpisodeDao.observeWatchedAtWithRuntime().test {
            awaitItem() shouldBe emptyList()
            cancelAndIgnoreRemainingEvents()
        }
        watchedEpisodeDao.observeMostWatchedShows(limit = 10).test {
            awaitItem() shouldBe emptyList()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return every watched show given two shows share a genre`() = runTest {
        addShow(OTHER_SHOW_TMDB_ID, year = "2019-05-05", genres = listOf("Drama", "Comedy"))
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW, showId = showIdForTraktId(OTHER_SHOW_TMDB_ID))

        watchedEpisodeDao.observeWatchedShowComposition().test {
            awaitItem() shouldContainExactlyInAnyOrder listOf(
                WatchedShowComposition(year = "2023-01-01", genres = listOf("Drama", "Action")),
                WatchedShowComposition(year = "2019-05-05", genres = listOf("Drama", "Comedy")),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return no genres given a watched show has none`() = runTest {
        addShowWithoutGenres(OTHER_SHOW_TMDB_ID)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW, showId = showIdForTraktId(OTHER_SHOW_TMDB_ID))

        watchedEpisodeDao.observeWatchedShowComposition().test {
            awaitItem() shouldContainExactlyInAnyOrder listOf(
                WatchedShowComposition(year = "2023-01-01", genres = listOf("Drama", "Action")),
                WatchedShowComposition(year = "2020-01-01", genres = null),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return no release year given a watched show has none`() = runTest {
        addShow(OTHER_SHOW_TMDB_ID, year = null, genres = listOf("Comedy"))
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW, showId = showIdForTraktId(OTHER_SHOW_TMDB_ID))

        watchedEpisodeDao.observeWatchedShowComposition().test {
            awaitItem() shouldContainExactlyInAnyOrder listOf(
                WatchedShowComposition(year = "2023-01-01", genres = listOf("Drama", "Action")),
                WatchedShowComposition(year = null, genres = listOf("Comedy")),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should return the episode before given it is watched in the same season`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        watch(episodeId = 102L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 2L, watchedAt = CHOSEN_TIME)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 3L) shouldBe
            PreviousEpisodeWatch(seasonNumber = SEASON_1_NUMBER, episodeNumber = 2L, watchedAt = CHOSEN_TIME)
    }

    @Test
    fun `should return the last episode of the season before given the first episode of a season`() = runTest {
        watch(episodeId = 107L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 7L, watchedAt = CHOSEN_TIME)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_2_NUMBER, 1L) shouldBe
            PreviousEpisodeWatch(seasonNumber = SEASON_1_NUMBER, episodeNumber = 7L, watchedAt = CHOSEN_TIME)
    }

    @Test
    fun `should return no watch before given only an earlier episode is watched`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 3L) shouldBe null
    }

    @Test
    fun `should return no watch before given the first episode of the show`() = runTest {
        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 1L) shouldBe null
    }

    @Test
    fun `should return no watch before given the episode before has an unknown date`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = WatchedDate.UNKNOWN_MILLIS)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 2L) shouldBe null
    }

    @Test
    fun `should return no watch before given the watch of the episode before waits for deletion`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        watchedEpisodeDao.updatePendingAction(readWatchedRow(episodeNumber = 1L).watched_id, WatchedEpisodeSyncOperation.DELETE)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 2L) shouldBe null
    }

    @Test
    fun `should return the episode before given its watch has no episode link`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 2L) shouldBe
            PreviousEpisodeWatch(seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = CHOSEN_TIME)
    }

    @Test
    fun `should return no watch before given only a special comes before the first season`() = runTest {
        insertSpecials()
        watch(episodeId = 2L, seasonNumber = SEASON_0_NUMBER, episodeNumber = 2L, watchedAt = NOW)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 1L) shouldBe null
    }

    @Test
    fun `should return the special before given a later special`() = runTest {
        insertSpecials()
        watch(episodeId = 1L, seasonNumber = SEASON_0_NUMBER, episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_0_NUMBER, 2L) shouldBe
            PreviousEpisodeWatch(seasonNumber = SEASON_0_NUMBER, episodeNumber = 1L, watchedAt = NOW)
    }

    @Test
    fun `should remove a watch with no episode link given its episode is marked unwatched`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME, action = WatchedEpisodeSyncOperation.UPLOAD)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList().shouldBeEmpty()
    }

    @Test
    fun `should queue the removal of a watch with no episode link given the provider knows it`() = runTest {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = testShowId,
            episode_id = null,
            season_number = SEASON_1_NUMBER,
            episode_number = 1L,
            watched_at = CHOSEN_TIME,
            trakt_id = 9001L,
            synced_at = CHOSEN_TIME,
            pending_action = WatchedEpisodeSyncOperation.NOTHING.value,
        )

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        readWatchedRow(episodeNumber = 1L).pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should queue the removal of an episode given its synced watch has no provider id`() = runTest {
        addSyncedWatch(episodeNumber = 1L, watchedAt = CHOSEN_TIME, syncedAt = CHOSEN_TIME, traktId = null)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        readWatchedRow(episodeNumber = 1L).pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should queue the removal of a season given its synced watches have no provider id`() = runTest {
        addSyncedWatch(episodeNumber = 1L, watchedAt = CHOSEN_TIME, syncedAt = CHOSEN_TIME, traktId = null)
        addSyncedWatch(episodeNumber = 2L, watchedAt = CHOSEN_TIME, syncedAt = CHOSEN_TIME, traktId = null)

        watchedEpisodeDao.markSeasonAsUnwatched(TEST_SHOW_ID, SEASON_1_NUMBER, includeSpecials = false)

        readWatchedRow(episodeNumber = 1L).pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
        readWatchedRow(episodeNumber = 2L).pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should queue no removal given the date of a watch that was never sent is changed`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        watchedEpisodeDao.updateWatchedDate(
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
            includeSpecials = false,
            watchedAt = CHOSEN_TIME,
        )
        watchedAtFor(episodeNumber = 1L) shouldBe CHOSEN_TIME

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList().shouldBeEmpty()
    }

    @Test
    fun `should queue the second removal given an earlier version sent the watch without recording it`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME, episodeId = 101L)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        readWatchedRow(episodeNumber = 1L).pending_action shouldBe WatchedEpisodeSyncOperation.DELETE.value
    }

    @Test
    fun `should remove both watches given its episode is also watched under another number`() = runTest {
        markWatchedRow(episodeNumber = 2L, watchedAt = NOW, episodeId = 101L, action = WatchedEpisodeSyncOperation.UPLOAD)
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME, action = WatchedEpisodeSyncOperation.UPLOAD)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList().shouldBeEmpty()
    }

    @Test
    fun `should keep a watch linked to another episode given it holds the number of the unwatched episode`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME, episodeId = 102L)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        watchedAtFor(episodeNumber = 1L) shouldBe CHOSEN_TIME
    }

    @Test
    fun `should keep the watch of a show given the unwatched episode belongs to another show`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME)
        addShow(OTHER_SHOW_TMDB_ID, year = "2020-01-01", genres = null)
        val otherShowId = showIdForTraktId(OTHER_SHOW_TMDB_ID)
        database.seasonsQueries.upsert(
            id = Id(900L),
            show_id = otherShowId,
            season_number = SEASON_1_NUMBER,
            title = "Season 1",
            overview = "First season",
            episode_count = 1L,
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(901L),
            season_id = Id(900L),
            show_id = otherShowId,
            title = "Episode 1",
            overview = "Episode 1 overview",
            episode_number = 1L,
            runtime = 45L,
            image_url = null,
            ratings = 8.0,
            vote_count = 10L,
            first_aired = LocalDate(2023, 1, 1).toEpochMillis(),
        )

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 901L, includeSpecials = false)

        watchedAtFor(episodeNumber = 1L) shouldBe CHOSEN_TIME
    }

    @Test
    fun `should give no watches given the episode is not watched`() = runTest {
        watch(episodeId = 102L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 2L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should give one watch given the episode is watched once`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            val watches = awaitItem()
            watches.map { it.watchedAt } shouldBe listOf(NOW)
            watches.map { it.isRewatch } shouldBe listOf(false)
        }
    }

    @Test
    fun `should give the newest watch first given the episode has two rewatches`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        val sessionId = openRewatchSession()
        rewatch(sessionId = sessionId, episodeId = 101L, watchedAt = CHOSEN_TIME)
        rewatch(sessionId = sessionId, episodeId = 101L, watchedAt = LATER_FOLLOW)
        rewatch(sessionId = sessionId, episodeId = 102L, watchedAt = CHOSEN_TIME)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            val watches = awaitItem()
            watches.map { it.watchedAt } shouldBe listOf(CHOSEN_TIME, LATER_FOLLOW, NOW)
            watches.map { it.isRewatch } shouldBe listOf(true, true, false)
        }
    }

    @Test
    fun `should give an unknown date last given a watch has no date`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = WatchedDate.UNKNOWN_MILLIS)
        rewatch(sessionId = openRewatchSession(), episodeId = 101L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            val watches = awaitItem()
            watches.map { it.watchedAt } shouldBe listOf(NOW, null)
            watches.map { it.isRewatch } shouldBe listOf(true, false)
        }
    }

    @Test
    fun `should give both watches given they have the same time`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        val sessionId = openRewatchSession()
        rewatch(sessionId = sessionId, episodeId = 101L, watchedAt = NOW)
        rewatch(sessionId = sessionId, episodeId = 101L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            val watches = awaitItem()
            watches.map { it.watchedAt } shouldBe listOf(NOW, NOW, NOW)
            watches.map { it.isRewatch } shouldBe listOf(true, true, false)
            watches.map { it.id }.distinct() shouldHaveSize 3
        }
    }

    @Test
    fun `should give the watch given its row has no episode link`() = runTest {
        markWatchedRow(episodeNumber = 1L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().map { it.watchedAt } shouldBe listOf(NOW)
        }
    }

    @Test
    fun `should give no watches given the removal of the watch waits for sync`() = runTest {
        addSyncedWatch(episodeNumber = 1L, watchedAt = NOW, syncedAt = NOW)
        rewatch(sessionId = openRewatchSession(), episodeId = 101L, watchedAt = CHOSEN_TIME)

        watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should give no watches given the removal is already synced`() = runTest {
        watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
        database.watchedEpisodesQueries.updatePendingAction(
            pending_action = "SYNCED_DELETE",
            id = readWatchedRow(episodeNumber = 1L).watched_id,
        )

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should give no watches given only the later watches are left`() = runTest {
        rewatch(sessionId = openRewatchSession(), episodeId = 101L, watchedAt = NOW)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should give each change given the episode is marked then rewatched then redated then removed`() = runTest {
        val sessionId = openRewatchSession()

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            awaitItem().shouldBeEmpty()

            watch(episodeId = 101L, seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = NOW)
            awaitItem().map { it.watchedAt } shouldBe listOf(NOW)

            rewatch(sessionId = sessionId, episodeId = 101L, watchedAt = LATER_FOLLOW)
            awaitItem().map { it.watchedAt } shouldBe listOf(LATER_FOLLOW, NOW)

            watchedEpisodeDao.updateWatchedDate(TEST_SHOW_ID, SEASON_1_NUMBER, 1L, includeSpecials = false, watchedAt = CHOSEN_TIME)
            awaitItem().map { it.watchedAt } shouldBe listOf(CHOSEN_TIME, LATER_FOLLOW)

            watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should give one first watch given the episode is also watched under another number`() = runTest {
        markWatchedRow(episodeNumber = 2L, watchedAt = NOW, episodeId = 101L, action = WatchedEpisodeSyncOperation.UPLOAD)
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME, action = WatchedEpisodeSyncOperation.UPLOAD)

        watchedEpisodeDao.observeEpisodeWatches(101L).test {
            val watches = awaitItem()
            watches.map { it.watchedAt } shouldBe listOf(NOW)
            watches.map { it.isRewatch } shouldBe listOf(false)

            watchedEpisodeDao.markAsUnwatched(TEST_SHOW_ID, episodeId = 101L, includeSpecials = false)

            awaitItem().shouldBeEmpty()
        }
        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId).executeAsList().shouldBeEmpty()
    }

    @Test
    fun `should list an episode of a season once given it is also watched under another number`() = runTest {
        markWatchedRow(episodeNumber = 2L, watchedAt = NOW, episodeId = 101L)
        markWatchedRow(episodeNumber = 1L, watchedAt = CHOSEN_TIME)

        val episodes = database.episodesQueries.episodesBySeasonId(Id(SEASON_1_ID)).executeAsList()

        episodes.map { it.episode_id.id } shouldBe episodes.map { it.episode_id.id }.distinct()
        episodes.map { it.episode_number } shouldBe episodes.map { it.episode_number }.sorted()
        episodes.filter { it.is_watched == 1L }.map { it.episode_id.id } shouldBe listOf(101L)
    }

    private fun openRewatchSession(): Long {
        database.rewatchQueries.openSession(showId = testShowId, startedAt = NOW)
        return database.rewatchQueries.lastInsertRowId().executeAsOne()
    }

    private fun rewatch(sessionId: Long, episodeId: Long, watchedAt: Long) {
        val _ = database.rewatchQueries.addEpisodeToSession(sessionId = sessionId, episodeId = Id(episodeId), watchedAt = watchedAt)
    }

    private suspend fun watch(episodeId: Long, seasonNumber: Long, episodeNumber: Long, watchedAt: Long) {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = episodeId,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = false,
            watchedAt = watchedAt,
        )
    }

    private fun insertSpecials() {
        database.seasonsQueries.upsert(
            id = Id(SEASON_0_ID),
            show_id = testShowId,
            season_number = SEASON_0_NUMBER,
            title = "Specials",
            overview = "Specials",
            episode_count = SEASON_0_EPISODE_COUNT.toLong(),
            image_url = null,
        )
        repeat(SEASON_0_EPISODE_COUNT) { index ->
            database.episodesQueries.upsert(
                id = Id(index + 1L),
                season_id = Id(SEASON_0_ID),
                show_id = testShowId,
                title = "Special ${index + 1}",
                overview = "Special ${index + 1} overview",
                episode_number = index + 1L,
                runtime = 45L,
                image_url = null,
                ratings = 8.0,
                vote_count = 10L,
                first_aired = LocalDate(2022, 12, 1).toEpochMillis(),
            )
        }
    }

    private fun setShowRuntime(runtime: Long) {
        database.tvShowQueries.updateRuntime(runtime = runtime, tmdbId = Id<TmdbId>(TEST_SHOW_ID))
    }

    @Test
    fun `should return the episode id given the watch arrived before the episode was saved`() = runTest {
        markWatchedRow(episodeNumber = 2L, watchedAt = 1_000L)

        watchedEpisodeDao.observeRecentlyWatched(limit = 10).test {
            awaitItem().single().episodeId shouldBe 102L
        }
    }

    private fun markWatchedRow(
        episodeNumber: Long,
        watchedAt: Long,
        episodeId: Long? = null,
        showId: Id<ShowId> = testShowId,
        action: WatchedEpisodeSyncOperation = WatchedEpisodeSyncOperation.NOTHING,
    ) {
        database.watchedEpisodesQueries.upsert(
            show_id = showId,
            episode_id = episodeId?.let { Id<EpisodeId>(it) },
            season_number = SEASON_1_NUMBER,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            pending_action = action.value,
        )
    }

    private fun addSyncedWatch(episodeNumber: Long, watchedAt: Long, syncedAt: Long, traktId: Long? = 9000L + episodeNumber) {
        database.watchedEpisodesQueries.upsertFromTrakt(
            show_id = testShowId,
            episode_id = Id(100L + episodeNumber),
            season_number = SEASON_1_NUMBER,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            trakt_id = traktId,
            synced_at = syncedAt,
            pending_action = WatchedEpisodeSyncOperation.NOTHING.value,
        )
    }

    private fun readWatchedRow(episodeNumber: Long, seasonNumber: Long = SEASON_1_NUMBER) =
        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId)
            .executeAsList()
            .first { it.season_number == seasonNumber && it.episode_number == episodeNumber }

    private fun libraryOrder(): List<Long> =
        database.followedShowsQueries.followedShows().executeAsList().map { it.show_id.id }

    private fun watchedAtFor(episodeNumber: Long, seasonNumber: Long = SEASON_1_NUMBER): Long =
        database.watchedEpisodesQueries.getWatchedEpisodes(testShowId)
            .executeAsList()
            .single { it.season_number == seasonNumber && it.episode_number == episodeNumber }
            .watched_at

    private fun insertShowMetadata() {
        database.showMetadataQueries.upsert(
            show_id = testShowId,
            season_count = 2L,
            episode_count = (SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT).toLong(),
            status = "Returning Series",
        )
    }

    private fun followTestShow(followedAt: Long) {
        database.followedShowsQueries.upsert(
            showId = testShowId,
            tmdbId = Id<TmdbId>(TEST_SHOW_ID),
            followedAt = followedAt,
            pendingAction = "NOTHING",
        )
    }

    private fun unfollowTestShow() {
        database.followedShowsQueries.updatePendingActionForShowId(pendingAction = "DELETE", showId = testShowId)
    }

    private fun dropTestShow(pendingAction: String) {
        database.droppedShowsQueries.upsert(
            showId = testShowId,
            droppedAt = 1_000L,
            pendingAction = pendingAction,
        )
    }

    private fun followOtherShow(followedAt: Long) {
        addShowWithoutGenres(OTHER_SHOW_TMDB_ID)
        database.followedShowsQueries.upsert(
            showId = showIdForTraktId(OTHER_SHOW_TMDB_ID),
            tmdbId = Id<TmdbId>(OTHER_SHOW_TMDB_ID),
            followedAt = followedAt,
            pendingAction = "NOTHING",
        )
    }

    private fun clearFirstAired() {
        database.episodesQueries.updateFirstAired(
            firstAired = null,
            showId = testShowId,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 1L,
        )
    }

    private fun setFirstEpisodeRuntime(runtime: Long) {
        database.episodesQueries.upsert(
            id = Id(101L),
            season_id = Id(SEASON_1_ID),
            show_id = testShowId,
            title = "Episode 1",
            overview = "Episode 1 overview",
            episode_number = 1L,
            runtime = runtime,
            image_url = "/episode1.jpg",
            ratings = 8.5,
            vote_count = 50L,
            first_aired = LocalDate(2023, 1, 1).toEpochMillis(),
        )
    }

    private fun addShowWithoutGenres(tmdbId: Long) {
        addShow(tmdbId, year = "2020-01-01", genres = null)
    }

    private fun addShow(tmdbId: Long, year: String?, genres: List<String>?) {
        database.tvShowQueries.upsert(
            tmdb_id = Id(tmdbId),
            name = "show-$tmdbId",
            overview = "overview",
            language = "en",
            year = year,
            ratings = 5.0,
            vote_count = 10,
            genres = genres,
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private fun observeEpisodesToMark(showTmdbId: Long) = watchedEpisodeDao.observeUnwatchedCountInPreviousSeasons(
        showId = showTmdbId,
        seasonNumber = EpisodeRepository.ALL_SEASONS,
        includeSpecials = false,
    )

    private fun addAiredEpisode(showTmdbId: Long) {
        val showId = database.tvShowQueries.getShowIdByTmdbId(Id(showTmdbId)).executeAsOne()
        database.seasonsQueries.upsert(
            id = Id(NEW_SEASON_ID),
            show_id = showId,
            season_number = 1L,
            title = "Season 1",
            overview = "First season",
            episode_count = 1L,
            image_url = null,
        )
        database.episodesQueries.upsert(
            id = Id(NEW_EPISODE_ID),
            season_id = Id(NEW_SEASON_ID),
            show_id = showId,
            title = "Episode 1",
            overview = "Episode 1 overview",
            episode_number = 1L,
            runtime = 45L,
            image_url = null,
            ratings = 8.0,
            vote_count = 10L,
            first_aired = LocalDate(2023, 1, 1).toEpochMillis(),
        )
    }

    private fun clearGenres() {
        database.tvShowQueries.updateWatchedShowGenres(
            genres = null,
            tmdbId = Id(TEST_SHOW_ID),
        )
    }

    private fun insertTestData() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(TEST_SHOW_ID),
            name = TEST_SHOW_NAME,
            overview = TEST_SHOW_OVERVIEW,
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama", "Action"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = "/test1.jpg",
            backdrop_path = "/backdrop1.jpg",
        )

        testShowId = showIdForTraktId(TEST_SHOW_ID)

        database.seasonsQueries.upsert(
            id = Id(SEASON_1_ID),
            show_id = testShowId,
            season_number = SEASON_1_NUMBER,
            title = "Season 1",
            overview = "First season",
            episode_count = SEASON_1_EPISODE_COUNT.toLong(),
            image_url = "/season1.jpg",
        )

        database.seasonsQueries.upsert(
            id = Id(SEASON_2_ID),
            show_id = testShowId,
            season_number = SEASON_2_NUMBER,
            title = "Season 2",
            overview = "Second season",
            episode_count = SEASON_2_EPISODE_COUNT.toLong(),
            image_url = "/season2.jpg",
        )

        repeat(SEASON_1_EPISODE_COUNT) { episodeIndex ->
            val episodeNumber = episodeIndex + 1
            val episodeId = 100L + episodeNumber
            database.episodesQueries.upsert(
                id = Id(episodeId),
                season_id = Id(SEASON_1_ID),
                show_id = testShowId,
                title = "Episode $episodeNumber",
                overview = "Episode $episodeNumber overview",
                episode_number = episodeNumber.toLong(),
                runtime = 45L,
                image_url = "/episode$episodeNumber.jpg",
                ratings = 8.5,
                vote_count = 50L,
                first_aired = LocalDate(2023, 1, episodeNumber).toEpochMillis(),
            )
        }

        repeat(SEASON_2_EPISODE_COUNT) { episodeIndex ->
            val episodeNumber = episodeIndex + 1
            val episodeId = 200L + episodeNumber
            database.episodesQueries.upsert(
                id = Id(episodeId),
                season_id = Id(SEASON_2_ID),
                show_id = testShowId,
                title = "Episode $episodeNumber",
                overview = "Season 2 Episode $episodeNumber overview",
                episode_number = episodeNumber.toLong(),
                runtime = 45L,
                image_url = "/s2e$episodeNumber.jpg",
                ratings = 9.0,
                vote_count = 75L,
                first_aired = LocalDate(2023, 2, 20).toEpochMillis(),
            )
        }

        database.followedShowsQueries.upsert(
            showId = testShowId,
            tmdbId = Id<TmdbId>(TEST_SHOW_ID),
            followedAt = Clock.System.now().toEpochMilliseconds(),
            pendingAction = "NOTHING",
        )
    }

    private companion object {
        private val FIRST_EPISODE_AIRED = LocalDate(2023, 1, 1).toEpochMillis() + 1.hours.inWholeMilliseconds
        private val SECOND_EPISODE_AIRED = LocalDate(2023, 1, 2).toEpochMillis() + 1.hours.inWholeMilliseconds
        private const val EARLIER_FOLLOW = 1_500_000_000_000L
        private const val NOW = 1_700_000_000_000L
        private const val LATER_FOLLOW = 1_800_000_000_000L
        private const val CHOSEN_TIME = 1_900_000_000_000L
        private const val NEW_SHOW_TMDB_ID = 9_001L
        private const val NEW_SEASON_ID = 9_002L
        private const val NEW_EPISODE_ID = 9_003L
        private const val UNSAVED_SEASON_NUMBER = 3L
        private const val EPISODE_RUNTIME_MILLIS = 45L * 60_000L
    }
}
