package com.thomaskioko.tvmaniac.data.calendar.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.calendar.CalendarRemoteDataSource
import com.thomaskioko.tvmaniac.data.calendar.RemoteCalendarEntry
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.DatabaseTransactionRunner
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsDao
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class CalendarRefreshTest : BaseDatabaseTest() {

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
    private val requestManagerRepository = FakeRequestManagerRepository(isRecordingRequests = true)
    private val remoteDataSource = ProviderCalendar()

    private lateinit var calendarDao: DefaultCalendarDao

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        calendarDao = DefaultCalendarDao(database, showIdResolver, FakeDateTimeProvider(), dispatchers)
        insertShow(FIRST_SHOW)
        insertShow(SECOND_SHOW)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should list a followed show given the calendar opens for the first time`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)

        openCalendar(buildRepository()) { shows -> shows.awaitShows(FIRST_SHOW) }
    }

    @Test
    fun `should list the new show given a follow while the calendar is open`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        val repository = buildRepository()

        openCalendar(repository) { shows ->
            shows.awaitShows(FIRST_SHOW)
            followShows(FIRST_SHOW, SECOND_SHOW)
            shows.awaitShows(FIRST_SHOW, SECOND_SHOW)
        }
    }

    @Test
    fun `should list the new show given a follow while the calendar is closed`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        openCalendar(repository) { shows -> shows.awaitShows(FIRST_SHOW) }

        followShows(FIRST_SHOW, SECOND_SHOW)

        openCalendar(repository) { shows -> shows.awaitShows(FIRST_SHOW, SECOND_SHOW) }
    }

    @Test
    fun `should list the show again given an unfollow and a new follow on the same day`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW, SECOND_SHOW)
        val repository = buildRepository()
        openCalendar(repository) { shows -> shows.awaitShows(FIRST_SHOW, SECOND_SHOW) }

        unfollowShow(SECOND_SHOW)
        repository.fetchCalendar(START, END, forceRefresh = false)
        remoteDataSource.requests.last() shouldBe listOf(FIRST_SHOW)

        followShows(FIRST_SHOW, SECOND_SHOW)

        openCalendar(repository) { shows -> shows.awaitShows(FIRST_SHOW, SECOND_SHOW) }
    }

    @Test
    fun `should list the new show given a follow that syncs during a refresh`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        remoteDataSource.onFirstRequest = { followShows(FIRST_SHOW, SECOND_SHOW) }

        buildRepository().fetchCalendar(START, END, forceRefresh = true)

        listedShows() shouldBe listOf(FIRST_SHOW, SECOND_SHOW)
        remoteDataSource.requests shouldBe listOf(listOf(FIRST_SHOW), listOf(FIRST_SHOW, SECOND_SHOW))
    }

    @Test
    fun `should list every synced show given a sign out and a sign in`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        openCalendar(repository) { shows -> shows.awaitShows(FIRST_SHOW) }

        accountManager.setActiveProvider(null)
        calendarDao.deleteAll()
        requestManagerRepository.deleteAll()
        openCalendar(repository) { shows -> shows.awaitShows() }
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)

        openCalendar(repository) { shows ->
            shows.awaitShows(FIRST_SHOW)
            followShows(FIRST_SHOW, SECOND_SHOW)
            shows.awaitShows(FIRST_SHOW, SECOND_SHOW)
        }
    }

    @Test
    fun `should reuse the stored week given it was fetched today`() = runTest(testDispatcher) {
        followShows(FIRST_SHOW)
        val repository = buildRepository()

        repeat(2) { repository.fetchCalendar(START, END, forceRefresh = false) }

        remoteDataSource.requests.size shouldBe 1
    }

    @Test
    fun `should fetch the week again given its record is gone`() = runTest(testDispatcher) {
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        repository.fetchCalendar(START, END, forceRefresh = false)

        requestManagerRepository.deleteAll()
        repository.fetchCalendar(START, END, forceRefresh = false)

        remoteDataSource.requests.size shouldBe 2
    }

    @Test
    fun `should fetch the next week given it already holds an episode`() = runTest(testDispatcher) {
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        repository.fetchCalendar(START, END, forceRefresh = false)
        val nextWeek = START + DAY

        repository.fetchCalendar(nextWeek, END + DAY, forceRefresh = false)

        remoteDataSource.requests.size shouldBe 2
    }

    @Test
    fun `should reuse both weeks given the user goes back to the first week`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        val nextWeek = START + DAY
        repository.fetchCalendar(START, END, forceRefresh = false)
        repository.fetchCalendar(nextWeek, END + DAY, forceRefresh = false)
        repository.fetchCalendar(START, END, forceRefresh = false)

        remoteDataSource.requests.size shouldBe 2
    }

    @Test
    fun `should leave out the old response given a follow that syncs during a refresh`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        remoteDataSource.onFirstRequest = {
            followShows(FIRST_SHOW, SECOND_SHOW)
            remoteDataSource.failure = IllegalStateException("offline")
        }

        shouldThrow<IllegalStateException> { buildRepository().fetchCalendar(START, END, forceRefresh = true) }

        remoteDataSource.requests.size shouldBe 2
        listedShows() shouldBe emptyList()
    }

    @Test
    fun `should fetch the week again given it only holds shows the user does not follow`() = runTest(testDispatcher) {
        followShows(FIRST_SHOW)
        val repository = buildRepository()
        val airDate = remoteDataSource.airDate
        remoteDataSource.airDate = END + DAY
        repository.fetchCalendar(START, END, forceRefresh = false)
        calendarDao.upsertFromRemote(remoteDataSource.remoteEntry(SECOND_SHOW, airDate), posterPath = null)

        remoteDataSource.airDate = airDate
        repository.fetchCalendar(START, END, forceRefresh = false)

        listedShows() shouldBe listOf(FIRST_SHOW)
    }

    @Test
    fun `should ask for every UTC day given a week with a clock change`() {
        val start = Instant.parse("2026-10-20T22:00:00Z").toEpochMilliseconds()
        val end = Instant.parse("2026-10-27T23:00:00Z").toEpochMilliseconds()

        val calendarWeek = CalendarParams(startEpoch = start, endEpoch = end, syncedShowIds = emptySet())

        calendarWeek.startDate shouldBe "2026-10-20"
        calendarWeek.days shouldBe 8
    }

    @Test
    fun `should tell two weeks apart given one is an hour longer`() {
        val week = CalendarParams(startEpoch = START, endEpoch = END, syncedShowIds = setOf(FIRST_SHOW))

        (week.requestId == week.copy(endEpoch = END + HOUR).requestId) shouldBe false
    }

    @Test
    fun `should wait for the upload given a follow that is not synced yet`() = runTest(testDispatcher) {
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        followShows(FIRST_SHOW)
        val repository = buildRepository()

        openCalendar(repository) { shows ->
            shows.awaitShows(FIRST_SHOW)
            followShows(FIRST_SHOW, SECOND_SHOW, pendingShow = SECOND_SHOW)
            delay(200.milliseconds)
            followShows(FIRST_SHOW, SECOND_SHOW)
            shows.awaitShows(FIRST_SHOW, SECOND_SHOW)
        }

        remoteDataSource.requests shouldBe listOf(listOf(FIRST_SHOW), listOf(FIRST_SHOW, SECOND_SHOW))
    }

    @Test
    fun `should list the last day given a time zone three hours ahead of UTC`() = runTest(testDispatcher) {
        val start = START - 3 * HOUR
        val end = END - 3 * HOUR
        remoteDataSource.airDate = end - 1 * HOUR
        accountManager.setActiveProvider(SyncProviderSource.SIMKL)
        followShows(FIRST_SHOW)
        val repository = buildRepository()

        openCalendar(repository, start, end) { shows -> shows.awaitShows(FIRST_SHOW) }
    }

    private suspend fun openCalendar(
        repository: DefaultCalendarRepository,
        start: Long = START,
        end: Long = END,
        block: suspend (Flow<List<Long>?>) -> Unit,
    ) {
        withContext(Dispatchers.Default) {
            val shows = MutableStateFlow<List<Long>?>(null)
            val job = launch {
                repository.observeCalendarEntries(start, end)
                    .collect { entries -> shows.value = entries.map { it.showId }.sorted() }
            }
            block(shows)
            job.cancelAndJoin()
        }
    }

    private suspend fun Flow<List<Long>?>.awaitShows(vararg expected: Long) {
        var latest: List<Long>? = null
        val _ = withTimeoutOrNull(3.seconds) {
            onEach { latest = it }.first { it == expected.toList() }
        }
        latest shouldBe expected.toList()
    }

    private suspend fun listedShows(): List<Long> =
        calendarDao.observeEntriesBetweenDates(START, END).first().map { it.showId }.sorted()

    private fun unfollowShow(tmdbId: Long) {
        database.followedShowsQueries.deleteByShowId(showIdResolver.showIdForTmdbId(tmdbId) ?: error("no show for tmdb $tmdbId"))
        followedShowsDao.deleteByShowId(tmdbId)
    }

    private fun buildRepository(): DefaultCalendarRepository = DefaultCalendarRepository(
        store = CalendarStore(
            activeSource = { remoteDataSource },
            calendarDao = calendarDao,
            tvShowsDao = FakeTvShowsDao(),
            followedShowsDao = followedShowsDao,
            requestManagerRepository = requestManagerRepository,
            databaseTransactionRunner = ImmediateTransactionRunner(),
            dispatchers = dispatchers,
        ),
        calendarDao = calendarDao,
        followedShowsDao = followedShowsDao,
        accountManager = accountManager,
        requestManagerRepository = requestManagerRepository,
        syncObserver = FakeSyncObserver(),
        dispatchers = dispatchers,
    )

    private fun followShows(vararg tmdbIds: Long, pendingShow: Long? = null) {
        tmdbIds.forEach { tmdbId ->
            database.followedShowsQueries.upsert(
                showId = showIdResolver.showIdForTmdbId(tmdbId) ?: error("no show for tmdb $tmdbId"),
                tmdbId = Id(tmdbId),
                followedAt = 0L,
                pendingAction = if (tmdbId == pendingShow) "UPLOAD" else "NOTHING",
            )
        }
        followedShowsDao.setEntries(
            tmdbIds.map { tmdbId ->
                FollowedShowEntry(
                    id = tmdbId,
                    showId = tmdbId,
                    tmdbId = tmdbId,
                    followedAt = Instant.fromEpochMilliseconds(0),
                    pendingAction = if (tmdbId == pendingShow) PendingAction.UPLOAD else PendingAction.NOTHING,
                )
            },
        )
    }

    private fun insertShow(tmdbId: Long) {
        database.tvShowQueries.upsert(
            tmdb_id = Id(tmdbId),
            name = "Show $tmdbId",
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
    }

    private inner class ProviderCalendar : CalendarRemoteDataSource {
        var airDate: Long = START + DAY
        var onFirstRequest: () -> Unit = {}
        var failure: Exception? = null
        val requests = mutableListOf<List<Long>>()

        override val provider: SyncProviderSource = SyncProviderSource.SIMKL

        override suspend fun getCalendarEntries(startDate: String, days: Int): ApiResponse<List<RemoteCalendarEntry>> {
            val shows = followedShowsDao.entriesWithNoPendingAction().map { it.showId }
            requests += shows
            if (requests.size == 1) onFirstRequest() else failure?.let { throw it }
            val firstDay = Instant.parse("${startDate}T00:00:00Z").toEpochMilliseconds()
            if (airDate !in firstDay until firstDay + days * DAY) return ApiResponse.Success(emptyList())

            return ApiResponse.Success(shows.map { remoteEntry(it, airDate) })
        }

        fun remoteEntry(tmdbId: Long, airDate: Long): RemoteCalendarEntry = RemoteCalendarEntry(
            tmdbId = tmdbId,
            episodeTraktId = null,
            showTitle = "Show $tmdbId",
            episodeTitle = "Pilot",
            seasonNumber = 1,
            episodeNumber = 1,
            firstAiredIso = Instant.fromEpochMilliseconds(airDate).toString(),
            runtime = 45,
            overview = null,
            rating = null,
            votes = null,
        )
    }

    private class ImmediateTransactionRunner : DatabaseTransactionRunner {
        override fun <T> invoke(block: () -> T): T = block()
    }

    private companion object {
        private const val FIRST_SHOW = 1L
        private const val SECOND_SHOW = 2L
        private const val HOUR = 60L * 60 * 1000
        private const val DAY = 24L * HOUR
        private const val START = 10L * DAY
        private const val END = START + 7L * DAY
    }
}
