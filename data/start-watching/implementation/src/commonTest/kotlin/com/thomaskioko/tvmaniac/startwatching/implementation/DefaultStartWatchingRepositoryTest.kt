package com.thomaskioko.tvmaniac.startwatching.implementation

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsDao
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.followedshows.implementation.DefaultFollowedShowsDao
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.implementation.DefaultTvShowsDao
import com.thomaskioko.tvmaniac.startwatching.api.RemotePlanToWatchShow
import com.thomaskioko.tvmaniac.startwatching.testing.FakeStartWatchingRemoteDataSource
import com.thomaskioko.tvmaniac.tmdb.api.model.CreditsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.NetworksResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.TmdbShowDetailsResponse
import com.thomaskioko.tvmaniac.tmdb.api.model.VideosResponse
import com.thomaskioko.tvmaniac.tmdb.testing.FakeTmdbShowDetailsNetworkDataSource
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultStartWatchingRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val fakeAccountManager = FakeAccountManager()
    private val fakeTmdbDetailsSource = FakeTmdbShowDetailsNetworkDataSource()
    private val followedShowsSyncLock = Mutex()

    private lateinit var followedShowsDao: FollowedShowsDao

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAccountManager.setActiveProvider(SyncProviderSource.TRAKT)
        fakeTmdbDetailsSource.setDefaultShowDetails(
            ApiResponse.Success(buildTmdbDetailsResponse(id = TMDB_ID.toInt(), name = SHOW_TITLE)),
        )
        followedShowsDao = DefaultFollowedShowsDao(
            database = database,
            showIdResolver = showIdResolver,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    private fun TestScope.buildRepository(source: FakeStartWatchingRemoteDataSource): DefaultStartWatchingRepository {
        val store = StartWatchingWatchlistStore(
            activeSource = { source },
            tmdbDataSource = fakeTmdbDetailsSource,
            followedShowsDao = followedShowsDao,
            tvShowsDao = DefaultTvShowsDao(database = database, dispatchers = dispatchers),
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
            transactionRunner = ImmediateTransactionRunner(),
            formatterUtil = FakeFormatterUtil(),
            dispatchers = dispatchers,
        )
        return DefaultStartWatchingRepository(
            startWatchingStore = store,
            accountManager = fakeAccountManager,
            dao = DefaultStartWatchingDao(
                database = database,
                dispatchers = dispatchers,
                dateTimeProvider = FakeDateTimeProvider(),
            ),
            scope = backgroundScope,
            syncLock = followedShowsSyncLock,
        )
    }

    @Test
    fun `should leave the show unfollowed given the user follows and unfollows it during the start watching pull`() =
        runTest(testDispatcher) {
            followAndUnfollowDuringPull(forceRefresh = true)

            followedShowsDao.entryWithTmdbId(TMDB_ID) shouldBe null
        }

    @Test
    fun `should leave the show unfollowed given the user follows and unfollows it during a pull without force refresh`() =
        runTest(testDispatcher) {
            followAndUnfollowDuringPull(forceRefresh = false)

            followedShowsDao.entryWithTmdbId(TMDB_ID) shouldBe null
        }

    @Test
    fun `should follow the show given the show had no follow row during the start watching pull`() = runTest(testDispatcher) {
        val source = FakeStartWatchingRemoteDataSource(
            provider = SyncProviderSource.TRAKT,
            planToWatchResponse = ApiResponse.Success(listOf(planToWatchShow())),
        )
        val repository = buildRepository(source)

        repository.syncWatchlist(forceRefresh = true)

        followedShowsDao.entryWithTmdbId(TMDB_ID)?.pendingAction shouldBe PendingAction.NOTHING
    }

    private suspend fun TestScope.followAndUnfollowDuringPull(forceRefresh: Boolean) {
        val pullStarted = CompletableDeferred<Unit>()
        val providerAnswers = CompletableDeferred<Unit>()
        val source = FakeStartWatchingRemoteDataSource(
            provider = SyncProviderSource.TRAKT,
            planToWatchResponse = ApiResponse.Success(listOf(planToWatchShow())),
        )
        source.setStepWhileAnswering {
            pullStarted.complete(Unit)
            providerAnswers.await()
        }
        val repository = buildRepository(source)

        val pull = launch { repository.syncWatchlist(forceRefresh = forceRefresh) }
        pullStarted.await()

        insertFollowedShow(pendingAction = PendingAction.DELETE)
        val followRowId = followedShowsDao.entryWithTmdbId(TMDB_ID)?.id ?: error("Follow row is missing")
        val unfollowUpload = launch {
            followedShowsSyncLock.withLock {
                followedShowsDao.deleteByIdWithPendingAction(followRowId, PendingAction.DELETE)
            }
        }
        advanceUntilIdle()

        providerAnswers.complete(Unit)
        advanceUntilIdle()
        pull.join()
        unfollowUpload.join()
    }

    private fun planToWatchShow() = RemotePlanToWatchShow(
        tmdbId = TMDB_ID,
        imdbId = IMDB_ID,
        providerShowId = TRAKT_ID.toString(),
        provider = SyncProviderSource.TRAKT,
        title = SHOW_TITLE,
        year = 2022,
        followedAt = FOLLOWED_AT,
    )

    private fun insertFollowedShow(pendingAction: PendingAction) {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(TMDB_ID),
            name = SHOW_TITLE,
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        showIdForTraktId(traktId = TRAKT_ID, tmdbId = TMDB_ID)
        followedShowsDao.upsert(
            FollowedShowEntry(
                showId = TMDB_ID,
                tmdbId = TMDB_ID,
                followedAt = LOCAL_FOLLOWED_AT,
                pendingAction = pendingAction,
            ),
        )
    }

    private companion object {
        private const val TMDB_ID = 42L
        private const val TRAKT_ID = 1001L
        private const val IMDB_ID = "tt1234567"
        private const val SHOW_TITLE = "Test Show"
        private val FOLLOWED_AT = Instant.parse("2025-03-01T00:00:00Z")
        private val LOCAL_FOLLOWED_AT = Instant.parse("2025-01-01T00:00:00Z")
    }
}

private fun buildTmdbDetailsResponse(id: Int, name: String): TmdbShowDetailsResponse = TmdbShowDetailsResponse(
    adult = false,
    backdropPath = null,
    episodeRunTime = arrayListOf(),
    firstAirDate = null,
    genres = arrayListOf(),
    id = id,
    lastAirDate = null,
    lastEpisodeToAir = null,
    name = name,
    nextEpisodeToAir = null,
    networks = arrayListOf(NetworksResponse(id = 1, name = "Test Network")),
    numberOfEpisodes = 0,
    numberOfSeasons = 0,
    overview = "",
    popularity = 0.0,
    posterPath = null,
    seasons = arrayListOf(),
    status = "Returning Series",
    voteAverage = 0.0,
    voteCount = 0,
    videos = VideosResponse(results = arrayListOf()),
    credits = CreditsResponse(cast = arrayListOf()),
    originalLanguage = "en",
)
