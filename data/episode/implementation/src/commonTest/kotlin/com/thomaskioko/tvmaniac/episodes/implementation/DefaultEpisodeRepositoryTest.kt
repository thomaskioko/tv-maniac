package com.thomaskioko.tvmaniac.episodes.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.notifications.testing.FakeNotificationManager
import com.thomaskioko.tvmaniac.data.calendar.testing.FakeCalendarRemoteDataSource
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.api.WatchedEpisodeSyncOperation
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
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
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultEpisodesDao
import com.thomaskioko.tvmaniac.episodes.implementation.dao.DefaultWatchedEpisodeDao
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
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

private fun LocalDate.toEpochMillis(): Long =
    atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultEpisodeRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val coroutineDispatcher = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val fakeDateTimeProvider = FakeDateTimeProvider()
    private val watchedEpisodeDao = DefaultWatchedEpisodeDao(
        database = database,
        showIdResolver = showIdResolver,
        dispatchers = coroutineDispatcher,
        dateTimeProvider = fakeDateTimeProvider,
    )
    private val datastoreRepository = FakeDatastoreRepository()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        insertTestData()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should give the watch of an episode given it is marked as watched`() = runTest {
        markWatched(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)

        buildRepository().observeEpisodeWatches(101L).test {
            awaitItem().map { it.watchedAt } shouldBe listOf(FIRST_WATCHED_AT)
        }
    }

    @Test
    fun `should observe all seasons watch progress with correct counts`() = runTest {
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 101L, SEASON_1_NUMBER, 1L, false)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 102L, SEASON_1_NUMBER, 2L, false)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 103L, SEASON_1_NUMBER, 3L, false)
        watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 201L, SEASON_2_NUMBER, 1L, false)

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
    fun `should update all seasons progress when episode marked watched`() = runTest {
        watchedEpisodeDao.observeAllSeasonsWatchProgress(TEST_SHOW_ID).test {
            val initialProgress = awaitItem()
            initialProgress.first { it.seasonNumber == SEASON_1_NUMBER }.watchedCount shouldBe 0

            watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, 101L, SEASON_1_NUMBER, 1L, false)

            val updatedProgress = awaitItem()
            updatedProgress.first { it.seasonNumber == SEASON_1_NUMBER }.watchedCount shouldBe 1
        }
    }

    @Test
    fun `should return full progress percentage when season complete`() = runTest {
        repeat(SEASON_1_EPISODE_COUNT) { episodeIndex ->
            val episodeNumber = episodeIndex + 1
            val episodeId = 100L + episodeNumber
            watchedEpisodeDao.markAsWatched(TEST_SHOW_ID, episodeId, SEASON_1_NUMBER, episodeNumber.toLong(), false)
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
    fun `should keep the watch dates given a season with watched episodes is marked`() = runTest {
        insertSeason(seasonNumber = SEASON_3_NUMBER, episodeCount = 6)
        markWatched(SEASON_3_NUMBER, 1L, FIRST_WATCHED_AT)
        markWatched(SEASON_3_NUMBER, 2L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markSeasonWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_3_NUMBER)

        watchedDates(SEASON_3_NUMBER) shouldBe listOf(FIRST_WATCHED_AT, SECOND_WATCHED_AT, NOW, NOW, NOW, NOW)
    }

    @Test
    fun `should keep the watch dates given a season is marked with the seasons before it`() = runTest {
        insertSeason(seasonNumber = SEASON_3_NUMBER, episodeCount = 6)
        markWatched(SEASON_3_NUMBER, 1L, FIRST_WATCHED_AT)
        markWatched(SEASON_3_NUMBER, 2L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markSeasonAndPreviousSeasonsWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_3_NUMBER)

        watchedDates(SEASON_3_NUMBER) shouldBe listOf(FIRST_WATCHED_AT, SECOND_WATCHED_AT, NOW, NOW, NOW, NOW)
        watchedDates(SEASON_1_NUMBER) shouldBe List(SEASON_1_EPISODE_COUNT) { NOW }
    }

    @Test
    fun `should keep the watch dates given the watches have no episode link`() = runTest {
        markWatchedWithoutEpisodeLink(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)
        markWatchedWithoutEpisodeLink(SEASON_2_NUMBER, 1L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markSeasonAndPreviousSeasonsWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_2_NUMBER)

        watchedDates(SEASON_1_NUMBER).first() shouldBe FIRST_WATCHED_AT
        watchedDates(SEASON_2_NUMBER).first() shouldBe SECOND_WATCHED_AT
    }

    @Test
    fun `should count and mark only the other episodes given a watch before the marked episode has no episode link`() = runTest {
        markWatchedWithoutEpisodeLink(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 3L) shouldBe 2
        buildRepository().markEpisodeAndPreviousEpisodesWatched(
            showId = TEST_SHOW_ID,
            episodeId = episodeIdOf(SEASON_1_NUMBER, 3L),
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 3L,
        )

        watchedDates(SEASON_1_NUMBER) shouldBe listOf(FIRST_WATCHED_AT, NOW, NOW)
    }

    @Test
    fun `should leave out a watch with no episode link given the seasons before are counted`() = runTest {
        markWatchedWithoutEpisodeLink(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countSeason(SEASON_2_NUMBER, markPrevious = true) shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT - 1
    }

    @Test
    fun `should keep the watch of a renumbered episode given the season of its old number is marked`() = runTest {
        markWatchedUnderOldNumber(episodeId = episodeIdOf(SEASON_1_NUMBER, 1L), SEASON_2_NUMBER, 1L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countSeason(SEASON_2_NUMBER) shouldBe SEASON_2_EPISODE_COUNT - 1
        buildRepository().markSeasonWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_2_NUMBER)

        val watch = database.watchedEpisodesQueries
            .getWatchedEpisodesForSeason(showIdForTraktId(TEST_SHOW_ID), SEASON_2_NUMBER)
            .executeAsList()
            .first()
        watch.episode_id shouldBe Id(episodeIdOf(SEASON_1_NUMBER, 1L))
        watch.watched_at shouldBe FIRST_WATCHED_AT
    }

    @Test
    fun `should keep the watch of a renumbered episode given the whole show is marked`() = runTest {
        markWatchedUnderOldNumber(episodeId = episodeIdOf(SEASON_1_NUMBER, 1L), SEASON_2_NUMBER, 1L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markShowWatched(showId = TEST_SHOW_ID)

        watchedDates(SEASON_2_NUMBER).first() shouldBe FIRST_WATCHED_AT
    }

    @Test
    fun `should keep the last watched time of the show given a season with no unwatched episodes is marked`() = runTest {
        repeat(SEASON_1_EPISODE_COUNT) { markWatched(SEASON_1_NUMBER, it + 1L, FIRST_WATCHED_AT) }
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markSeasonWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_1_NUMBER)
        buildRepository().markSeasonAndPreviousSeasonsWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_1_NUMBER)

        database.continueWatchingQueries.entries().executeAsList().single().last_watched_at shouldBe FIRST_WATCHED_AT
    }

    @Test
    fun `should count the marked episode given a renumbered episode holds its number`() = runTest {
        markWatchedUnderOldNumber(episodeId = episodeIdOf(SEASON_1_NUMBER, 3L), SEASON_1_NUMBER, 2L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 2L) shouldBe 2
    }

    @Test
    fun `should leave out the marked episode given its watch has no episode link`() = runTest {
        markWatchedWithoutEpisodeLink(SEASON_1_NUMBER, 2L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 2L) shouldBe 1
    }

    @Test
    fun `should keep the date of an episode given it is marked while its season is marked`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)
        val repository = buildRepository()

        launch { repository.markSeasonWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_1_NUMBER) }
        launch { markWatched(SEASON_1_NUMBER, 3L, FIRST_WATCHED_AT) }
        advanceUntilIdle()

        watchedDates(SEASON_1_NUMBER)[2] shouldBe FIRST_WATCHED_AT
    }

    @Test
    fun `should save the air date of each episode given a season is marked with its air date`() = runTest {
        insertSeason(seasonNumber = SEASON_3_NUMBER, episodeCount = 1, firstAired = FIRST_WATCHED_AT)
        insertEpisode(seasonNumber = SEASON_3_NUMBER, episodeNumber = 2L, firstAired = SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        buildRepository().markSeasonWatched(showId = TEST_SHOW_ID, seasonNumber = SEASON_3_NUMBER, useReleaseDate = true)

        watchedDates(SEASON_3_NUMBER) shouldBe listOf(
            WatchedDate.releaseDateMillis(FIRST_WATCHED_AT, 45L),
            WatchedDate.releaseDateMillis(SECOND_WATCHED_AT, 45L),
        )
    }

    @Test
    fun `should give the watch of the episode before given it is watched`() = runTest {
        markWatched(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)

        buildRepository().getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 2L) shouldBe
            PreviousEpisodeWatch(seasonNumber = SEASON_1_NUMBER, episodeNumber = 1L, watchedAt = FIRST_WATCHED_AT)
    }

    @Test
    fun `should give no watch given the date of the episode before is unknown`() = runTest {
        markWatched(SEASON_1_NUMBER, 1L, WatchedDate.UNKNOWN_MILLIS)

        buildRepository().getPreviousEpisodeWatch(TEST_SHOW_ID, SEASON_1_NUMBER, 2L) shouldBe null
    }

    @Test
    fun `should count one given a single episode is marked`() = runTest {
        buildRepository().countEpisodesToMark(
            target = WatchedDateTarget.EPISODE,
            showId = TEST_SHOW_ID,
            seasonNumber = SEASON_1_NUMBER,
            episodeNumber = 4L,
        ) shouldBe 1
    }

    @Test
    fun `should count four given an episode with three unwatched before it is marked with them`() = runTest {
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 4L) shouldBe 4
    }

    @Test
    fun `should count only the earlier episodes given the marked episode is already watched`() = runTest {
        markWatched(SEASON_1_NUMBER, 2L, FIRST_WATCHED_AT)
        markWatched(SEASON_1_NUMBER, 4L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 4L) shouldBe 2
    }

    @Test
    fun `should count and mark only the earlier episodes given the marked episode is already watched`() = runTest {
        markWatched(SEASON_1_NUMBER, 3L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countUpToEpisode(SEASON_1_NUMBER, 3L) shouldBe 2
        markUpToEpisode(SEASON_1_NUMBER, 3L)

        watchedDates(SEASON_1_NUMBER) shouldBe listOf(NOW, NOW, FIRST_WATCHED_AT)
    }

    @Test
    fun `should keep the date of the marked episode given its watch has no episode link`() = runTest {
        markWatchedWithoutEpisodeLink(SEASON_1_NUMBER, 2L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        markUpToEpisode(SEASON_1_NUMBER, 2L)

        watchedDates(SEASON_1_NUMBER) shouldBe listOf(NOW, FIRST_WATCHED_AT)
    }

    @Test
    fun `should mark the chosen episode again given its watch waits for deletion`() = runTest {
        markWatched(SEASON_1_NUMBER, 2L, FIRST_WATCHED_AT)
        val watch = database.watchedEpisodesQueries.getWatchedEpisodes(showIdForTraktId(TEST_SHOW_ID)).executeAsOne()
        watchedEpisodeDao.updatePendingAction(watch.watched_id, WatchedEpisodeSyncOperation.DELETE)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        markUpToEpisode(SEASON_1_NUMBER, 2L)

        watchedDates(SEASON_1_NUMBER) shouldBe listOf(NOW, NOW)
    }

    @Test
    fun `should keep the last watched time of the show given nothing up to the episode is left to mark`() = runTest {
        repeat(2) { markWatched(SEASON_1_NUMBER, it + 1L, FIRST_WATCHED_AT) }
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        markUpToEpisode(SEASON_1_NUMBER, 2L)

        database.continueWatchingQueries.entries().executeAsList().single().last_watched_at shouldBe FIRST_WATCHED_AT
    }

    @Test
    fun `should count four given a season with two of six episodes watched is marked`() = runTest {
        insertSeason(seasonNumber = SEASON_3_NUMBER, episodeCount = 6)
        markWatched(SEASON_3_NUMBER, 1L, FIRST_WATCHED_AT)
        markWatched(SEASON_3_NUMBER, 2L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countSeason(SEASON_3_NUMBER) shouldBe 4
    }

    @Test
    fun `should leave out an episode that has not aired given its season is marked`() = runTest {
        insertSeason(seasonNumber = SEASON_3_NUMBER, episodeCount = 2)
        insertEpisode(seasonNumber = SEASON_3_NUMBER, episodeNumber = 3L, firstAired = NOT_YET_AIRED)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countSeason(SEASON_3_NUMBER) shouldBe 2
        countUpToEpisode(SEASON_3_NUMBER, 3L) shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT + 2
    }

    @Test
    fun `should count the seasons before given a season is marked with them`() = runTest {
        markWatched(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)
        markWatched(SEASON_2_NUMBER, 1L, SECOND_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countSeason(SEASON_2_NUMBER, markPrevious = true) shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT - 2
    }

    @Test
    fun `should leave out specials given the setting does not include them`() = runTest {
        insertSeason(seasonNumber = SEASON_0_NUMBER, episodeCount = 2)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countShow() shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT
        countSeason(SEASON_1_NUMBER, markPrevious = true) shouldBe SEASON_1_EPISODE_COUNT
        countUpToEpisode(SEASON_1_NUMBER, 1L) shouldBe 1
        countSeason(SEASON_0_NUMBER) shouldBe 2
    }

    @Test
    fun `should count specials given the setting includes them`() = runTest {
        insertSeason(seasonNumber = SEASON_0_NUMBER, episodeCount = 2)
        datastoreRepository.saveIncludeSpecials(true)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)

        countShow() shouldBe SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT + 2
        countSeason(SEASON_1_NUMBER, markPrevious = true) shouldBe SEASON_1_EPISODE_COUNT + 2
        countUpToEpisode(SEASON_1_NUMBER, 1L) shouldBe 3
    }

    @Test
    fun `should count as many episodes as the whole show mark changes`() = runTest {
        insertSeason(seasonNumber = SEASON_0_NUMBER, episodeCount = 2)
        markWatched(SEASON_1_NUMBER, 1L, FIRST_WATCHED_AT)
        fakeDateTimeProvider.setCurrentTimeMillis(NOW)
        val count = countShow()

        buildRepository().markShowWatched(showId = TEST_SHOW_ID)

        database.watchedEpisodesQueries.getWatchedEpisodes(showIdForTraktId(TEST_SHOW_ID))
            .executeAsList()
            .count { it.watched_at == NOW } shouldBe count
    }

    private suspend fun TestScope.countUpToEpisode(seasonNumber: Long, episodeNumber: Long): Int =
        buildRepository().countEpisodesToMark(
            target = WatchedDateTarget.EPISODE,
            showId = TEST_SHOW_ID,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            markPrevious = true,
        )

    private suspend fun TestScope.countSeason(seasonNumber: Long, markPrevious: Boolean = false): Int =
        buildRepository().countEpisodesToMark(
            target = WatchedDateTarget.SEASON,
            showId = TEST_SHOW_ID,
            seasonNumber = seasonNumber,
            markPrevious = markPrevious,
        )

    private suspend fun TestScope.countShow(): Int =
        buildRepository().countEpisodesToMark(target = WatchedDateTarget.SHOW, showId = TEST_SHOW_ID)

    private fun TestScope.buildRepository(): DefaultEpisodeRepository {
        val episodesDao = DefaultEpisodesDao(database, showIdResolver, coroutineDispatcher, fakeDateTimeProvider)
        return DefaultEpisodeRepository(
            watchedEpisodeDao = watchedEpisodeDao,
            datastoreRepository = datastoreRepository,
            syncRepository = FakeWatchedEpisodeSyncRepository(),
            episodesDao = episodesDao,
            dispatchers = coroutineDispatcher,
            upcomingEpisodesStore = UpcomingEpisodesStore(
                activeSource = { FakeCalendarRemoteDataSource() },
                episodesDao = episodesDao,
                requestManagerRepository = FakeRequestManagerRepository(),
                dispatchers = coroutineDispatcher,
            ),
            appScopeLauncher = FakeAppScopeLauncher(scope = this),
            syncObserver = FakeSyncObserver(),
            notificationManager = FakeNotificationManager(),
        )
    }

    private suspend fun markWatched(seasonNumber: Long, episodeNumber: Long, watchedAt: Long) {
        watchedEpisodeDao.markAsWatched(
            showId = TEST_SHOW_ID,
            episodeId = episodeIdOf(seasonNumber, episodeNumber),
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            includeSpecials = false,
            watchedAt = watchedAt,
        )
    }

    private fun markWatchedWithoutEpisodeLink(seasonNumber: Long, episodeNumber: Long, watchedAt: Long) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdForTraktId(TEST_SHOW_ID),
            episode_id = null,
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            pending_action = "NOTHING",
        )
    }

    private fun markWatchedUnderOldNumber(episodeId: Long, seasonNumber: Long, episodeNumber: Long, watchedAt: Long) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdForTraktId(TEST_SHOW_ID),
            episode_id = Id(episodeId),
            season_number = seasonNumber,
            episode_number = episodeNumber,
            watched_at = watchedAt,
            pending_action = "NOTHING",
        )
    }

    private suspend fun TestScope.markUpToEpisode(seasonNumber: Long, episodeNumber: Long) {
        buildRepository().markEpisodeAndPreviousEpisodesWatched(
            showId = TEST_SHOW_ID,
            episodeId = episodeIdOf(seasonNumber, episodeNumber),
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
        )
    }

    private fun watchedDates(seasonNumber: Long): List<Long> =
        database.watchedEpisodesQueries
            .getWatchedEpisodesForSeason(showIdForTraktId(TEST_SHOW_ID), seasonNumber)
            .executeAsList()
            .map { it.watched_at }

    private fun episodeIdOf(seasonNumber: Long, episodeNumber: Long): Long = seasonNumber * 100L + episodeNumber

    private fun insertSeason(
        seasonNumber: Long,
        episodeCount: Int,
        firstAired: Long? = LocalDate(2023, 3, 1).toEpochMillis(),
    ) {
        val showId = showIdForTraktId(TEST_SHOW_ID)
        val seasonId = 10L + seasonNumber
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = showId,
            season_number = seasonNumber,
            title = if (seasonNumber == 0L) "Specials" else "Season $seasonNumber",
            overview = "Season $seasonNumber",
            episode_count = episodeCount.toLong(),
            image_url = null,
        )
        repeat(episodeCount) { index ->
            insertEpisode(seasonNumber = seasonNumber, episodeNumber = index + 1L, firstAired = firstAired)
        }
    }

    private fun insertEpisode(seasonNumber: Long, episodeNumber: Long, firstAired: Long?) {
        database.episodesQueries.upsert(
            id = Id(episodeIdOf(seasonNumber, episodeNumber)),
            season_id = Id(10L + seasonNumber),
            show_id = showIdForTraktId(TEST_SHOW_ID),
            title = "Episode $episodeNumber",
            overview = "Episode $episodeNumber overview",
            episode_number = episodeNumber,
            runtime = 45L,
            image_url = null,
            ratings = 8.0,
            vote_count = 10L,
            first_aired = firstAired,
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

        val showId = showIdForTraktId(TEST_SHOW_ID)

        database.seasonsQueries.upsert(
            id = Id(SEASON_1_ID),
            show_id = showId,
            season_number = SEASON_1_NUMBER,
            title = "Season 1",
            overview = "First season",
            episode_count = SEASON_1_EPISODE_COUNT.toLong(),
            image_url = "/season1.jpg",
        )

        database.seasonsQueries.upsert(
            id = Id(SEASON_2_ID),
            show_id = showId,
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
                show_id = showId,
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
                show_id = showId,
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
            showId = showId,
            tmdbId = Id(TEST_SHOW_ID),
            followedAt = Clock.System.now().toEpochMilliseconds(),
            pendingAction = "NOTHING",
        )

        database.showMetadataQueries.upsert(
            show_id = showId,
            season_count = 2,
            episode_count = (SEASON_1_EPISODE_COUNT + SEASON_2_EPISODE_COUNT).toLong(),
            status = "Returning Series",
        )
    }

    private companion object {
        private const val SEASON_3_NUMBER = 3L
        private const val FIRST_WATCHED_AT = 1_600_000_000_000L
        private const val SECOND_WATCHED_AT = 1_650_000_000_000L
        private const val NOW = 1_700_000_000_000L
        private const val NOT_YET_AIRED = 1_800_000_000_000L
    }
}
