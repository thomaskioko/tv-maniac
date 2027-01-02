package com.thomaskioko.tvmaniac.data.calendar.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.calendar.CalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.CalendarRemoteDataSource
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.data.calendar.testing.FakeCalendarRemoteDataSource
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultCalendarRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val followedShowsDao = FakeFollowedShowsDao()
    private val accountManager = FakeAccountManager()
    private val requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false)
    private val tvShowsDao = FakeTvShowsDao()
    private val syncObserver = FakeSyncObserver()

    private lateinit var calendarDao: DefaultCalendarDao

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        calendarDao = DefaultCalendarDao(database, showIdResolver, FakeDateTimeProvider(), dispatchers)
        addShow()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should emit entries given followed shows become non-empty after login`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val repository = buildRepository()

        repository.observeCalendarEntries(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()

            followShow(tmdbId = TMDB_ID)

            var entries = awaitItem()
            while (entries.isEmpty()) entries = awaitItem()
            entries shouldHaveSize 1
            entries.first().showId shouldBe TMDB_ID

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not fetch given no active provider`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(null)
        val repository = buildRepository()

        val job = launch { repository.observeCalendarEntries(START_EPOCH, END_EPOCH).collect {} }
        followShow(tmdbId = TMDB_ID)
        advanceUntilIdle()

        database.calendarQueries.hasEntriesInRange(START_EPOCH, END_EPOCH).executeAsOne() shouldBe false

        job.cancel()
    }

    @Test
    fun `should report background sync error given fetch fails`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        val repository = buildRepository(
            activeSource = {
                FakeCalendarRemoteDataSource(
                    provider = SyncProviderSource.SIMKL,
                    calendarResponse = ApiResponse.Error.NetworkFailure(
                        kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity,
                    ),
                )
            },
        )

        val observeJob = launch { repository.observeCalendarEntries(START_EPOCH, END_EPOCH).collect {} }

        syncObserver.errors.test {
            awaitItem().shouldBeInstanceOf<SyncError.BackgroundSyncFailed>()
        }

        observeJob.cancel()
    }

    @Test
    fun `should list a followed show given the user has not watched an episode`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        followShow(tmdbId = TMDB_ID)

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)
        }
    }

    @Test
    fun `should list a started show given the user never followed it`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "NOTHING")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)
        }
    }

    @Test
    fun `should leave out a show given the user neither follows nor started it`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should leave out a show given the user unfollowed it with no watched episode`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        followShow(tmdbId = TMDB_ID, pendingAction = "DELETE")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should leave out a show given every watched episode waits for delete`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "DELETE")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should leave out a show given the deletion of every watched episode is already sent`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "SYNCED_DELETE")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should update the open calendar given a started show is dropped and then followed`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "NOTHING")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)

            dropShow(tmdbId = TMDB_ID, pendingAction = "UPLOAD")
            awaitItem().shouldBeEmpty()

            followShow(tmdbId = TMDB_ID, pendingAction = "UPLOAD")
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)
        }
    }

    @Test
    fun `should leave out a dropped show given the user watched an episode`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "NOTHING")
        followShow(tmdbId = TMDB_ID, pendingAction = "DELETE")
        dropShow(tmdbId = TMDB_ID, pendingAction = "UPLOAD")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().shouldBeEmpty()
        }
    }

    @Test
    fun `should list a started show given its dropped row waits for delete`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "NOTHING")
        dropShow(tmdbId = TMDB_ID, pendingAction = "DELETE")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)
        }
    }

    @Test
    fun `should list a dropped show given the user follows it again`() = runTest(testDispatcher) {
        calendarDao.upsert(calendarEntry(showId = TMDB_ID))
        watchEpisode(tmdbId = TMDB_ID, pendingAction = "NOTHING")
        dropShow(tmdbId = TMDB_ID, pendingAction = "UPLOAD")
        followShow(tmdbId = TMDB_ID, pendingAction = "UPLOAD")

        calendarDao.observeEntriesBetweenDates(START_EPOCH, END_EPOCH).test {
            awaitItem().map { it.showId } shouldBe listOf(TMDB_ID)
        }
    }

    private fun buildRepository(
        activeSource: () -> CalendarRemoteDataSource? = ::simklSource,
    ): DefaultCalendarRepository {
        val store = CalendarStore(
            activeSource = activeSource,
            calendarDao = calendarDao,
            tvShowsDao = tvShowsDao,
            followedShowsDao = followedShowsDao,
            requestManagerRepository = requestManagerRepository,
            databaseTransactionRunner = ImmediateTransactionRunner(),
            dispatchers = dispatchers,
        )
        return DefaultCalendarRepository(
            store = store,
            calendarDao = calendarDao,
            followedShowsDao = followedShowsDao,
            accountManager = accountManager,
            requestManagerRepository = requestManagerRepository,
            syncObserver = syncObserver,
            dispatchers = dispatchers,
        )
    }

    private fun simklSource(): CalendarRemoteDataSource = FakeCalendarRemoteDataSource(
        provider = SyncProviderSource.SIMKL,
        calendarResponse = if (followedShowsDao.entries().isEmpty()) {
            ApiResponse.Success(emptyList())
        } else {
            ApiResponse.Success(listOf(remoteEntry()))
        },
    )

    private fun remoteEntry(): RemoteCalendarEntry = RemoteCalendarEntry(
        tmdbId = TMDB_ID,
        episodeTraktId = null,
        showTitle = "Breaking Bad",
        episodeTitle = "Pilot",
        seasonNumber = 1,
        episodeNumber = 1,
        firstAiredIso = "1970-01-02T00:00:00Z",
        runtime = 45,
        overview = null,
        rating = null,
        votes = null,
    )

    private fun followShow(tmdbId: Long, pendingAction: String = "NOTHING") {
        database.followedShowsQueries.upsert(
            showId = showIdResolver.showIdForTmdbId(tmdbId) ?: error("no show for tmdb $tmdbId"),
            tmdbId = Id(tmdbId),
            followedAt = 0L,
            pendingAction = pendingAction,
        )
        followedShowsDao.setEntries(listOf(followedEntry()))
    }

    private fun dropShow(tmdbId: Long, pendingAction: String) {
        database.droppedShowsQueries.upsert(
            showId = showIdResolver.showIdForTmdbId(tmdbId) ?: error("no show for tmdb $tmdbId"),
            droppedAt = 0L,
            pendingAction = pendingAction,
        )
    }

    private fun watchEpisode(tmdbId: Long, pendingAction: String) {
        database.watchedEpisodesQueries.upsert(
            show_id = showIdResolver.showIdForTmdbId(tmdbId) ?: error("no show for tmdb $tmdbId"),
            episode_id = null,
            season_number = 1L,
            episode_number = 1L,
            watched_at = 0L,
            pending_action = pendingAction,
        )
    }

    private fun calendarEntry(showId: Long): CalendarEntry = CalendarEntry(
        showId = showId,
        episodeId = null,
        seasonId = null,
        seasonNumber = 1,
        episodeNumber = 1,
        episodeTitle = "Pilot",
        airDate = DAY_MILLIS,
        hasAirTime = true,
        showTitle = "Breaking Bad",
        showPosterPath = null,
        network = null,
        runtime = 45,
        overview = null,
        rating = null,
        votes = null,
        isWatched = false,
        hasAired = true,
        isShowFollowed = true,
    )

    private fun followedEntry(): FollowedShowEntry = FollowedShowEntry(
        id = 1L,
        showId = TMDB_ID,
        tmdbId = TMDB_ID,
        followedAt = Instant.fromEpochMilliseconds(0),
    )

    private fun addShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id(TMDB_ID),
            name = "Breaking Bad",
            overview = "",
            language = "en",
            year = "2024",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showIdForTraktId(TMDB_ID)
    }

    private class ImmediateTransactionRunner : DatabaseTransactionRunner {
        override fun <T> invoke(block: () -> T): T = block()
    }

    private companion object {
        private const val TMDB_ID = 1L
        private const val START_EPOCH = 0L
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
        private const val END_EPOCH = 7L * DAY_MILLIS
    }
}
