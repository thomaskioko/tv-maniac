package com.thomaskioko.tvmaniac.seasondetails.implementation

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.ShowSeasons
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsDao
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class DefaultSeasonDetailsRepositoryTest : BaseDatabaseTest() {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val tmdbSource = FakeTmdbSeasonSource()
    private val seasonsRepository = FakeSeasonsRepository()
    private val requestManagerRepository = FakeRequestManagerRepository(isRecordingRequests = true)
    private val episodesDao = IgnoringEpisodesDao()
    private val seasonDetailsDao by lazy { DefaultSeasonDetailsDao(database, showIdResolver, dispatchers) }
    private val repository by lazy {
        DefaultSeasonDetailsRepository(
            store = SeasonDetailsStore(
                tmdbRemoteDataSource = tmdbSource,
                castDao = DatabaseCastDao(database),
                episodesDao = episodesDao,
                seasonsDao = FakeSeasonsDao(),
                seasonDetailsDao = seasonDetailsDao,
                showIdResolver = showIdResolver,
                tmdbSeasonMapper = TmdbSeasonMapper(FakeFormatterUtil(), FakeDateTimeProvider()),
                formatterUtil = FakeFormatterUtil(),
                requestManagerRepository = requestManagerRepository,
                databaseTransactionRunner = ImmediateTransactionRunner,
                dispatchers = dispatchers,
            ),
            dao = seasonDetailsDao,
            episodesDao = episodesDao,
            seasonsRepository = seasonsRepository,
            datastoreRepository = FakeDatastoreRepository(),
            requestManagerRepository = requestManagerRepository,
            dateTimeProvider = FakeDateTimeProvider(),
        )
    }

    @BeforeTest
    fun setUp() {
        insertShow()
        insertSeason(seasonNumber = 1, episodeCount = 1)
        insertSeason(seasonNumber = 2, episodeCount = 0)
        insertSeason(seasonNumber = 3, episodeCount = 1)
        insertEpisode(seasonNumber = 1)
        insertEpisode(seasonNumber = 3)
        seasonsRepository.setSeasonsResult(
            listOf(1L, 2L, 3L).map { seasonNumber ->
                ShowSeasons(
                    show_id = Id(SHOW_TMDB_ID),
                    season_id = Id(seasonNumber),
                    season_title = "Season $seasonNumber",
                    season_number = seasonNumber,
                )
            },
        )
    }

    @AfterTest
    fun tearDown() {
        closeDb()
    }

    @Test
    fun `should load the other seasons and save the sync time given TMDB answers 404 for an unaired season`() = runTest(testDispatcher) {
        tmdbSource.setAnswer(UNAIRED_SEASON) { notFound() }

        repository.syncShowSeasonDetails(SHOW_TMDB_ID, forceRefresh = true)

        tmdbSource.answeredSeasons() shouldBe listOf(1L, 3L)
        repository.isShowSeasonSyncExpired(SHOW_TMDB_ID) shouldBe false
    }

    @Test
    fun `should load the other seasons and save the sync time given TMDB answers 404 for a season with episodes`() =
        runTest(testDispatcher) {
            tmdbSource.setAnswer(AIRED_SEASON) { notFound() }

            repository.syncShowSeasonDetails(SHOW_TMDB_ID, forceRefresh = true)

            tmdbSource.answeredSeasons() shouldBe listOf(2L, 3L)
            repository.isShowSeasonSyncExpired(SHOW_TMDB_ID) shouldBe false
        }

    @Test
    fun `should stop and not save the sync time given a network error`() = runTest(testDispatcher) {
        tmdbSource.setAnswer(UNAIRED_SEASON) {
            ApiResponse.Error.NetworkFailure(ApiResponse.Error.NetworkFailure.Kind.Connectivity)
        }

        val error = shouldThrowAny { repository.syncShowSeasonDetails(SHOW_TMDB_ID, forceRefresh = true) }

        error.toSyncError().shouldBeInstanceOf<SyncError.Retryable.NetworkError>()
        tmdbSource.answeredSeasons() shouldBe listOf(1L)
        repository.isShowSeasonSyncExpired(SHOW_TMDB_ID) shouldBe true
    }

    @Test
    fun `should stop and not save the sync time given the sync is cancelled`() = runTest(testDispatcher) {
        val isSeasonRequested = CompletableDeferred<Unit>()
        tmdbSource.setAnswer(UNAIRED_SEASON) {
            isSeasonRequested.complete(Unit)
            awaitCancellation()
        }

        val sync = launch { repository.syncShowSeasonDetails(SHOW_TMDB_ID, forceRefresh = true) }
        isSeasonRequested.await()
        sync.cancel()
        sync.join()

        tmdbSource.answeredSeasons() shouldBe listOf(1L)
        repository.isShowSeasonSyncExpired(SHOW_TMDB_ID) shouldBe true
    }

    @Test
    fun `should load the other previous seasons given TMDB answers 404 for one of them`() = runTest(testDispatcher) {
        tmdbSource.setAnswer(UNAIRED_SEASON) { notFound() }

        repository.syncPreviousSeasonsEpisodes(SHOW_TMDB_ID, beforeSeasonNumber = 4, forceRefresh = true)

        tmdbSource.answeredSeasons() shouldBe listOf(1L, 3L)
    }

    @Test
    fun `should not fail given TMDB answers 404 for an unaired season`() = runTest(testDispatcher) {
        tmdbSource.setAnswer(UNAIRED_SEASON) { notFound() }

        repository.fetchSeasonDetails(param(UNAIRED_SEASON), forceRefresh = true)

        repository.observeSeasonDetails(param(UNAIRED_SEASON)).first().isUnaired shouldBe true
    }

    @Test
    fun `should fail given TMDB answers 404 for a season with episodes`() = runTest(testDispatcher) {
        tmdbSource.setAnswer(AIRED_SEASON) { notFound() }

        val error = shouldThrowAny { repository.fetchSeasonDetails(param(AIRED_SEASON), forceRefresh = true) }

        error.toSyncError().shouldBeInstanceOf<SyncError.Permanent.NotFound>()
        repository.observeSeasonDetails(param(AIRED_SEASON)).first().isUnaired shouldBe false
    }

    @Test
    fun `should not be unaired given an announced season with a stored episode`() = runTest(testDispatcher) {
        insertEpisode(seasonNumber = UNAIRED_SEASON)

        repository.observeSeasonDetails(param(UNAIRED_SEASON)).first().isUnaired shouldBe false
    }

    private fun notFound() =
        ApiResponse.Error.HttpError<Nothing>(code = 404, errorBody = null, errorMessage = "Not found")

    private fun param(seasonNumber: Long) =
        SeasonDetailsParam(showId = SHOW_TMDB_ID, seasonId = seasonNumber, seasonNumber = seasonNumber)

    private fun insertShow() {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(SHOW_TMDB_ID),
            name = "Test Show",
            overview = "",
            language = null,
            year = null,
            ratings = 0.0,
            vote_count = 0L,
            genres = null,
            status = null,
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
    }

    private fun insertSeason(seasonNumber: Long, episodeCount: Long) {
        database.seasonsQueries.upsert(
            id = Id(seasonNumber),
            show_id = internalShowId(),
            season_number = seasonNumber,
            episode_count = episodeCount,
            title = "Season $seasonNumber",
            overview = null,
            image_url = null,
        )
    }

    private fun insertEpisode(seasonNumber: Long) {
        database.episodesQueries.upsert(
            id = Id(seasonNumber * 100),
            season_id = Id(seasonNumber),
            show_id = internalShowId(),
            title = "Episode 1",
            overview = "",
            runtime = null,
            vote_count = 0L,
            ratings = 0.0,
            episode_number = 1L,
            image_url = null,
            first_aired = null,
        )
    }

    private fun internalShowId(): Id<ShowId> = checkNotNull(showIdResolver.showIdForTmdbId(SHOW_TMDB_ID))

    private companion object {
        private const val SHOW_TMDB_ID = 4000L
        private const val AIRED_SEASON = 1L
        private const val UNAIRED_SEASON = 2L
    }
}
