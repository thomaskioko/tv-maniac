package com.thomaskioko.tvmaniac.data.ratings.implementation

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.data.ratings.api.RatingsRemoteDataSource
import com.thomaskioko.tvmaniac.data.ratings.api.RemoteShowRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRemoteDataSource
import com.thomaskioko.tvmaniac.database.test.BaseDatabaseTest
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Provider
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.shows.api.ShowToPersist
import com.thomaskioko.tvmaniac.shows.api.toDbProvider
import com.thomaskioko.tvmaniac.shows.testing.FakeTvShowsDao
import com.thomaskioko.tvmaniac.syncstate.api.SyncError
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError as NetworkSyncError

@OptIn(ExperimentalCoroutinesApi::class)
internal class DefaultRatingsRepositoryTest : BaseDatabaseTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val dateTimeProvider = FakeDateTimeProvider()
    private val remoteDataSource = FakeRatingsRemoteDataSource()
    private val logger = FakeLogger()
    private var activeRemoteSource: FakeRatingsRemoteDataSource? = remoteDataSource
    private val tvShowsDao = FakeTvShowsDao()
    private val requestManagerRepository = FakeRequestManagerRepository()
    private lateinit var ratingsDao: DefaultRatingsDao
    private lateinit var providerMetaDao: DefaultProviderMetaDao
    private lateinit var ratingsStore: RatingsStore

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        ratingsDao = DefaultRatingsDao(database, dispatchers)
        providerMetaDao = DefaultProviderMetaDao(database, dispatchers)
        ratingsStore = RatingsStore(
            activeSource = { activeRemoteSource },
            providerMetaDao = providerMetaDao,
            ratingsDao = ratingsDao,
            database = database,
            requestManagerRepository = requestManagerRepository,
            dateTimeProvider = dateTimeProvider,
            dispatchers = dispatchers,
        )
        addShow(showId = SHOW_ID)
        tvShowsDao.upsert(
            ShowToPersist(
                showId = Id(SHOW_ID),
                tmdbId = Id(TMDB_ID),
                name = "Test Show",
                overview = "",
                ratings = 0.0,
                voteCount = 0,
            ),
        )
        tvShowsDao.setTmdbIdForLocalShowId(showId = SHOW_ID, tmdbId = TMDB_ID)
        tvShowsDao.setLocalShowIdForTmdbId(tmdbId = TMDB_ID, showId = SHOW_ID)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        closeDb()
    }

    @Test
    fun `should persist pending action as upload immediately after rating a show`() = runTest {
        val repository = buildRepository(FakeSyncObserver())

        repository.rateShow(showId = TMDB_ID, rating = 8)

        val entries = ratingsDao.showRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().userRating shouldBe 8L
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should show the rating given the show is saved after it is observed`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        val secondShowId = addSecondShow()
        ratingsDao.upsertShowUserRating(
            showId = secondShowId,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.NOTHING,
        )

        repository.observeShowRating(SECOND_TMDB_ID).test {
            awaitItem().userRating shouldBe null

            tvShowsDao.setLocalShowIdForTmdbId(tmdbId = SECOND_TMDB_ID, showId = secondShowId)
            awaitItem().userRating shouldBe 7

            repository.rateShow(showId = SECOND_TMDB_ID, rating = 9)
            awaitItem().userRating shouldBe 9
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should store the ratings the provider already holds given syncUserRatings succeeds`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        tvShowsDao.setLocalShowIdForTmdbId(tmdbId = TMDB_ID, showId = SHOW_ID)
        remoteDataSource.setUserRatingsResponse(
            ApiResponse.Success(listOf(RemoteShowRating(tmdbId = TMDB_ID, userRating = 8))),
        )

        repository.syncUserRatings()

        ratingsDao.observeShowRating(SHOW_ID).test {
            val entry = awaitItem()
            entry?.userRating shouldBe 8L
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should leave the response body out of the logged line given the provider fails to return ratings`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.setUserRatingsResponse(
            ApiResponse.Error.HttpError(code = 403, errorBody = """{"user":"jane-doe"}""", errorMessage = "jane-doe is blocked"),
        )

        repository.syncUserRatings()

        logger.breadcrumbs.size shouldBe 1
        logger.breadcrumbs.first() shouldNotContain "jane-doe"
        logger.breadcrumbs.first() shouldContain "403"
    }

    @Test
    fun `should keep a rating waiting to upload given syncUserRatings returns a different one`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        tvShowsDao.setLocalShowIdForTmdbId(tmdbId = TMDB_ID, showId = SHOW_ID)
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 10L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setUserRatingsResponse(
            ApiResponse.Success(listOf(RemoteShowRating(tmdbId = TMDB_ID, userRating = 3))),
        )

        repository.syncUserRatings()

        ratingsDao.observeShowRating(SHOW_ID).test {
            val entry = awaitItem()
            entry?.userRating shouldBe 10L
            entry?.pendingAction shouldBe PendingAction.UPLOAD
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should skip a rating for a show that is not stored given syncUserRatings succeeds`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.setUserRatingsResponse(
            ApiResponse.Success(listOf(RemoteShowRating(tmdbId = DISTINCT_TMDB_ID, userRating = 8))),
        )

        repository.syncUserRatings()

        ratingsDao.observeUserRatingDistribution().test {
            awaitItem() shouldBe emptyMap()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should do nothing given no account is signed in`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        activeRemoteSource = null
        remoteDataSource.setUserRatingsResponse(
            ApiResponse.Success(listOf(RemoteShowRating(tmdbId = TMDB_ID, userRating = 8))),
        )

        repository.syncUserRatings()

        ratingsDao.observeUserRatingDistribution().test {
            awaitItem() shouldBe emptyMap()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should flip pending action to nothing given syncPendingRatings succeeds`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 9L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(ApiResponse.Success(Unit))

        repository.syncPendingRatings()

        ratingsDao.observeShowRating(SHOW_ID).test {
            val entry = awaitItem()
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should push the tmdb id resolved from the local show id given syncPendingRatings succeeds`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        val secondShowId = addShow(showId = SECOND_TMDB_ID)
        tvShowsDao.setTmdbIdForLocalShowId(showId = secondShowId, tmdbId = DISTINCT_TMDB_ID)
        tvShowsDao.setLocalShowIdForTmdbId(tmdbId = DISTINCT_TMDB_ID, showId = secondShowId)
        remoteDataSource.setAddShowRatingResponse(ApiResponse.Success(Unit))

        repository.rateShow(showId = DISTINCT_TMDB_ID, rating = 8)
        repository.syncPendingRatings()

        remoteDataSource.lastAddShowRatingTmdbId shouldBe DISTINCT_TMDB_ID
        ratingsDao.showRatingsWithUploadPendingAction().shouldBeEmpty()
        ratingsDao.observeShowRating(secondShowId).test {
            val entry = awaitItem()
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should leave pending action as upload and log background sync failure given syncPendingRatings fails`() = runTest {
        val syncObserver = FakeSyncObserver()
        val repository = buildRepository(syncObserver)
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"),
        )

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem()
            event.shouldBeInstanceOf<SyncError.BackgroundSyncFailed>()
        }

        val entries = ratingsDao.showRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should leave the error message out of the logged text given a show rating fails to upload`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"),
        )

        repository.syncPendingRatings()

        logger.recordedWarnings.map { it.message } shouldBe listOf("Could not upload rating for show $SHOW_ID")
    }

    @Test
    fun `should name the show one time given a show rating fails to upload`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        addPendingShowRating(showId = SHOW_ID)
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"),
        )

        repository.syncPendingRatings()

        val warning = logger.recordedWarnings.single()
        warning.tag shouldBe "ratings_sync"
        warning.message shouldBe "Could not upload rating for show $SHOW_ID"
        warning.throwable.shouldBeInstanceOf<ApiHttpException>()
        warning.throwable.message shouldBe "HTTP 500: boom"
    }

    @Test
    fun `should record a network error given a show rating upload loses the connection`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        addPendingShowRating(showId = SHOW_ID)
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        logger.recordedWarnings.single().throwable.toSyncError().shouldBeInstanceOf<NetworkSyncError.Retryable.NetworkError>()
    }

    @Test
    fun `should record an offline error given a show rating upload finds the device offline`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        addPendingShowRating(showId = SHOW_ID)
        remoteDataSource.setAddShowRatingResponse(ApiResponse.Error.OfflineError())

        repository.syncPendingRatings()

        logger.recordedWarnings.single().throwable.toSyncError().shouldBeInstanceOf<NetworkSyncError.Retryable.Offline>()
    }

    @Test
    fun `should send no more show ratings given a show rating upload loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingShowRating(showId = SHOW_ID)
        addPendingShowRating(showId = addSecondShow())
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.addedShowTmdbIds.size shouldBe 1
    }

    @Test
    fun `should send no more show ratings given a show rating upload finds the device offline`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingShowRating(showId = SHOW_ID)
        addPendingShowRating(showId = addSecondShow())
        remoteDataSource.setAddShowRatingResponse(ApiResponse.Error.OfflineError())

        repository.syncPendingRatings()

        recordingSource.addedShowTmdbIds.size shouldBe 1
    }

    @Test
    fun `should send the next show rating given a show rating upload fails for good`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingShowRating(showId = SHOW_ID)
        addPendingShowRating(showId = addSecondShow())
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "gone"),
        )

        repository.syncPendingRatings()

        recordingSource.addedShowTmdbIds.size shouldBe 2
    }

    @Test
    fun `should send no season rating given a show rating upload loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addSeason(seasonId = SEASON_ID)
        addPendingShowRating(showId = SHOW_ID)
        ratingsDao.upsertSeasonUserRating(
            seasonId = SEASON_ID,
            userRating = 6L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.addedSeasonIds.shouldBeEmpty()
    }

    @Test
    fun `should send no more show removals given a show removal loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingShowRating(showId = SHOW_ID, pendingAction = PendingAction.DELETE)
        addPendingShowRating(showId = addSecondShow(), pendingAction = PendingAction.DELETE)
        remoteDataSource.setRemoveShowRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.removedShowTmdbIds.size shouldBe 1
        ratingsDao.showRatingsWithDeletePendingAction().size shouldBe 2
    }

    @Test
    fun `should send no more season ratings given a season rating upload loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingSeasonRatings(pendingAction = PendingAction.UPLOAD)
        remoteDataSource.setAddSeasonRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.addedSeasonIds.size shouldBe 1
        ratingsDao.seasonRatingsWithUploadPendingAction().size shouldBe 2
    }

    @Test
    fun `should send no more season removals given a season removal loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingSeasonRatings(pendingAction = PendingAction.DELETE)
        remoteDataSource.setRemoveSeasonRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.removedSeasonIds.size shouldBe 1
        ratingsDao.seasonRatingsWithDeletePendingAction().size shouldBe 2
    }

    @Test
    fun `should send no more episode ratings given an episode rating upload loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingEpisodeRatings(pendingAction = PendingAction.UPLOAD)
        remoteDataSource.setAddEpisodeRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.addedEpisodeIds.size shouldBe 1
        ratingsDao.episodeRatingsWithUploadPendingAction().size shouldBe 2
    }

    @Test
    fun `should send no more episode removals given an episode removal loses the connection`() = runTest {
        val recordingSource = RecordingRatingUploads(remoteDataSource)
        val repository = buildRepository(FakeSyncObserver(), activeSource = { recordingSource })
        addPendingEpisodeRatings(pendingAction = PendingAction.DELETE)
        remoteDataSource.setRemoveEpisodeRatingResponse(
            ApiResponse.Error.NetworkFailure(kind = ApiResponse.Error.NetworkFailure.Kind.Connectivity),
        )

        repository.syncPendingRatings()

        recordingSource.removedEpisodeIds.size shouldBe 1
        ratingsDao.episodeRatingsWithDeletePendingAction().size shouldBe 2
    }

    @Test
    fun `should send one error given two show ratings fail to upload in one run`() = runTest {
        val syncObserver = FakeSyncObserver()
        val repository = buildRepository(syncObserver)
        val secondShowId = addShow(showId = SECOND_TMDB_ID)
        tvShowsDao.setTmdbIdForLocalShowId(showId = secondShowId, tmdbId = SECOND_TMDB_ID)
        listOf(SHOW_ID, secondShowId).forEach { showId ->
            ratingsDao.upsertShowUserRating(
                showId = showId,
                userRating = 7L,
                ratedAt = dateTimeProvider.nowMillis(),
                pendingAction = PendingAction.UPLOAD,
            )
        }
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "boom"),
        )

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem() as SyncError.BackgroundSyncFailed
            event.cause?.message shouldBe "HTTP 404: boom"
            expectNoEvents()
        }

        ratingsDao.showRatingsWithUploadPendingAction().size shouldBe 2
        logger.recordedWarnings.map { it.message } shouldContainExactlyInAnyOrder listOf(
            "Could not upload rating for show $SHOW_ID",
            "Could not upload rating for show $secondShowId",
        )
    }

    @Test
    fun `should leave the error message out of the logged text given the rating upload throws`() = runTest {
        val uploadCrash = IllegalStateException("episode upload crashed")
        val repository = buildRepository(FakeSyncObserver(), activeSource = { EpisodeUploadThrows(remoteDataSource, uploadCrash) })
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        ratingsDao.upsertEpisodeUserRating(
            episodeId = EPISODE_ID,
            userRating = 4L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )

        repository.syncPendingRatings()

        logger.recordedWarnings.filter { it.throwable == uploadCrash }.map { it.message } shouldBe listOf("Could not upload ratings")
    }

    @Test
    fun `should send the first failed rating given an episode upload throws after a show rating fails`() = runTest {
        val syncObserver = FakeSyncObserver()
        val uploadCrash = IllegalStateException("episode upload crashed")
        val repository = buildRepository(syncObserver, activeSource = { EpisodeUploadThrows(remoteDataSource, uploadCrash) })
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        ratingsDao.upsertEpisodeUserRating(
            episodeId = EPISODE_ID,
            userRating = 4L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "boom"),
        )

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem() as SyncError.BackgroundSyncFailed
            event.cause?.message shouldBe "HTTP 404: boom"
            expectNoEvents()
        }

        logger.recordedWarnings.map { it.throwable } shouldContain uploadCrash
    }

    @Test
    fun `should send the first failed rating given an episode upload is cancelled after a show rating fails`() =
        runTest {
            val syncObserver = FakeSyncObserver()
            val cancellation = CancellationException("cancelled")
            val repository = buildRepository(syncObserver, activeSource = { EpisodeUploadThrows(remoteDataSource, cancellation) })
            addSeason(seasonId = SEASON_ID)
            addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
            ratingsDao.upsertShowUserRating(
                showId = SHOW_ID,
                userRating = 7L,
                ratedAt = dateTimeProvider.nowMillis(),
                pendingAction = PendingAction.UPLOAD,
            )
            ratingsDao.upsertEpisodeUserRating(
                episodeId = EPISODE_ID,
                userRating = 4L,
                ratedAt = dateTimeProvider.nowMillis(),
                pendingAction = PendingAction.UPLOAD,
            )
            remoteDataSource.setAddShowRatingResponse(
                ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "boom"),
            )

            syncObserver.errors.test {
                shouldThrow<CancellationException> { repository.syncPendingRatings() } shouldBe cancellation

                val event = awaitItem() as SyncError.BackgroundSyncFailed
                event.cause?.message shouldBe "HTTP 404: boom"
                expectNoEvents()
            }
        }

    @Test
    fun `should send the first failed rating given a season upload is unauthenticated after a show rating fails`() = runTest {
        val syncObserver = FakeSyncObserver()
        val repository = buildRepository(syncObserver)
        addSeason(seasonId = SEASON_ID)
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        ratingsDao.upsertSeasonUserRating(
            seasonId = SEASON_ID,
            userRating = 6L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddShowRatingResponse(
            ApiResponse.Error.HttpError(code = 404, errorBody = null, errorMessage = "boom"),
        )
        remoteDataSource.setAddSeasonRatingResponse(ApiResponse.Unauthenticated)

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem() as SyncError.BackgroundSyncFailed
            event.cause?.message shouldBe "HTTP 404: boom"
            expectNoEvents()
        }
    }

    @Test
    fun `should emit combined user and community rating given both are cached`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.provider = SyncProviderSource.TRAKT
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 9L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.NOTHING,
        )
        providerMetaDao.upsertProviderRating(
            showId = SHOW_ID,
            provider = Provider.TRAKT,
            rating = 8.4,
            voteCount = 500,
            lastSyncedAt = dateTimeProvider.nowMillis(),
        )

        repository.observeShowRating(TMDB_ID).test {
            val rating = awaitItem()
            rating.userRating shouldBe 9
            rating.communityRating shouldBe 8.4
            rating.communityVotes shouldBe 500
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit null community rating given no active sync provider`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        activeRemoteSource = null
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 6L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.NOTHING,
        )

        repository.observeShowRating(TMDB_ID).test {
            val rating = awaitItem()
            rating.userRating shouldBe 6
            rating.communityRating.shouldBeNull()
            rating.communityVotes.shouldBeNull()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should not throw given refreshCommunityRating cannot resolve a provider show id`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.provider = SyncProviderSource.TRAKT

        repository.refreshCommunityRating(TMDB_ID, forceRefresh = true)
    }

    @Test
    fun `should save the provider user rating given refreshCommunityRating fetches it`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.provider = SyncProviderSource.TRAKT
        addProviderShowId(SHOW_ID, SyncProviderSource.TRAKT, externalId = 555L)
        remoteDataSource.setUserRatingResponse(ApiResponse.Success(7))

        repository.refreshCommunityRating(TMDB_ID, forceRefresh = true)

        ratingsDao.observeShowRating(SHOW_ID).test {
            val entry = awaitItem()
            entry?.userRating shouldBe 7L
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should keep the pending local rating given a provider user rating is fetched`() = runTest {
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.provider = SyncProviderSource.TRAKT
        addProviderShowId(SHOW_ID, SyncProviderSource.TRAKT, externalId = 555L)
        ratingsDao.upsertShowUserRating(
            showId = SHOW_ID,
            userRating = 5L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setUserRatingResponse(ApiResponse.Success(7))

        repository.refreshCommunityRating(TMDB_ID, forceRefresh = true)

        ratingsDao.observeShowRating(SHOW_ID).test {
            val entry = awaitItem()
            entry?.userRating shouldBe 5L
            entry?.pendingAction shouldBe PendingAction.UPLOAD
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should persist show rating keyed by the local show id given rateShow receives the tmdb id`() = runTest {
        val localShowId = addShow(showId = THIRD_TMDB_ID)
        tvShowsDao.setLocalShowIdForTmdbId(tmdbId = THIRD_TMDB_ID, showId = localShowId)
        val repository = buildRepository(FakeSyncObserver())

        repository.rateShow(showId = THIRD_TMDB_ID, rating = 8)

        repository.observeShowRating(THIRD_TMDB_ID).test {
            val rating = awaitItem()
            rating.userRating shouldBe 8
            cancelAndConsumeRemainingEvents()
        }
        ratingsDao.observeShowRating(localShowId).test {
            val entry = awaitItem()
            entry?.showId shouldBe localShowId
            entry?.showId shouldNotBe THIRD_TMDB_ID
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should persist pending action as upload immediately after rating a season`() = runTest {
        addSeason(seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())

        repository.rateSeason(seasonId = SEASON_ID, rating = 7)

        val entries = ratingsDao.seasonRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().userRating shouldBe 7L
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should flip season pending action to nothing given syncPendingRatings succeeds`() = runTest {
        addSeason(seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertSeasonUserRating(
            seasonId = SEASON_ID,
            userRating = 8L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddSeasonRatingResponse(ApiResponse.Success(Unit))

        repository.syncPendingRatings()

        ratingsDao.observeSeasonRating(SEASON_ID).test {
            val entry = awaitItem()
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should leave season pending action as upload and log background sync failure given syncPendingRatings fails`() = runTest {
        addSeason(seasonId = SEASON_ID)
        val syncObserver = FakeSyncObserver()
        val repository = buildRepository(syncObserver)
        ratingsDao.upsertSeasonUserRating(
            seasonId = SEASON_ID,
            userRating = 6L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddSeasonRatingResponse(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"),
        )

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem()
            event.shouldBeInstanceOf<SyncError.BackgroundSyncFailed>()
        }

        val entries = ratingsDao.seasonRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should emit season user rating given observeSeasonRating is collected`() = runTest {
        addSeason(seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertSeasonUserRating(
            seasonId = SEASON_ID,
            userRating = 9L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.NOTHING,
        )

        repository.observeSeasonRating(SEASON_ID).test {
            val rating = awaitItem()
            rating.userRating shouldBe 9
            rating.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should persist locally and sync as no-op given active provider has no season rating api`() = runTest {
        addSeason(seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())
        remoteDataSource.setAddSeasonRatingResponse(ApiResponse.Success(Unit))

        repository.rateSeason(seasonId = SEASON_ID, rating = 5)
        repository.syncPendingRatings()

        ratingsDao.observeSeasonRating(SEASON_ID).test {
            val entry = awaitItem()
            entry?.userRating shouldBe 5L
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should persist pending action as upload immediately after rating an episode`() = runTest {
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())

        repository.rateEpisode(episodeId = EPISODE_ID, rating = 6)

        val entries = ratingsDao.episodeRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().userRating shouldBe 6L
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should flip episode pending action to nothing given syncPendingRatings succeeds`() = runTest {
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertEpisodeUserRating(
            episodeId = EPISODE_ID,
            userRating = 8L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddEpisodeRatingResponse(ApiResponse.Success(Unit))

        repository.syncPendingRatings()

        ratingsDao.observeEpisodeRating(EPISODE_ID).test {
            val entry = awaitItem()
            entry?.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should leave episode pending action as upload and log background sync failure given syncPendingRatings fails`() = runTest {
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        val syncObserver = FakeSyncObserver()
        val repository = buildRepository(syncObserver)
        ratingsDao.upsertEpisodeUserRating(
            episodeId = EPISODE_ID,
            userRating = 4L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.UPLOAD,
        )
        remoteDataSource.setAddEpisodeRatingResponse(
            ApiResponse.Error.HttpError(code = 500, errorBody = null, errorMessage = "boom"),
        )

        syncObserver.errors.test {
            repository.syncPendingRatings()

            val event = awaitItem()
            event.shouldBeInstanceOf<SyncError.BackgroundSyncFailed>()
        }

        val entries = ratingsDao.episodeRatingsWithUploadPendingAction()
        entries.size shouldBe 1
        entries.first().pendingAction shouldBe PendingAction.UPLOAD
    }

    @Test
    fun `should emit episode user rating given observeEpisodeRating is collected`() = runTest {
        addSeason(seasonId = SEASON_ID)
        addEpisode(episodeId = EPISODE_ID, seasonId = SEASON_ID)
        val repository = buildRepository(FakeSyncObserver())
        ratingsDao.upsertEpisodeUserRating(
            episodeId = EPISODE_ID,
            userRating = 3L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = PendingAction.NOTHING,
        )

        repository.observeEpisodeRating(EPISODE_ID).test {
            val rating = awaitItem()
            rating.userRating shouldBe 3
            rating.pendingAction shouldBe PendingAction.NOTHING
            cancelAndConsumeRemainingEvents()
        }
    }

    private fun addPendingShowRating(showId: Long, pendingAction: PendingAction = PendingAction.UPLOAD) {
        ratingsDao.upsertShowUserRating(
            showId = showId,
            userRating = 7L,
            ratedAt = dateTimeProvider.nowMillis(),
            pendingAction = pendingAction,
        )
    }

    private fun addPendingSeasonRatings(pendingAction: PendingAction) {
        listOf(SEASON_ID, SECOND_SEASON_ID).forEach { seasonId ->
            addSeason(seasonId = seasonId)
            ratingsDao.upsertSeasonUserRating(
                seasonId = seasonId,
                userRating = 6L,
                ratedAt = dateTimeProvider.nowMillis(),
                pendingAction = pendingAction,
            )
        }
    }

    private fun addPendingEpisodeRatings(pendingAction: PendingAction) {
        addSeason(seasonId = SEASON_ID)
        listOf(EPISODE_ID, SECOND_EPISODE_ID).forEach { episodeId ->
            addEpisode(episodeId = episodeId, seasonId = SEASON_ID)
            ratingsDao.upsertEpisodeUserRating(
                episodeId = episodeId,
                userRating = 4L,
                ratedAt = dateTimeProvider.nowMillis(),
                pendingAction = pendingAction,
            )
        }
    }

    private fun addSecondShow(): Long {
        val secondShowId = addShow(showId = SECOND_TMDB_ID)
        tvShowsDao.setTmdbIdForLocalShowId(showId = secondShowId, tmdbId = SECOND_TMDB_ID)
        return secondShowId
    }

    private fun buildRepository(
        syncObserver: FakeSyncObserver,
        activeSource: () -> RatingsRemoteDataSource? = { activeRemoteSource },
    ): DefaultRatingsRepository =
        DefaultRatingsRepository(
            ratingsDao = ratingsDao,
            tvShowsDao = tvShowsDao,
            providerMetaDao = providerMetaDao,
            ratingsStore = ratingsStore,
            activeSource = activeSource,
            syncObserver = syncObserver,
            dateTimeProvider = dateTimeProvider,
            logger = logger,
        )

    private fun addProviderShowId(showId: Long, provider: SyncProviderSource, externalId: Long) {
        database.tvshowExternalIdQueries.insert(
            showId = Id(showId),
            provider = provider.toDbProvider(),
            externalId = externalId.toString(),
        )
    }

    private fun addShow(showId: Long): Long {
        database.tvShowQueries.upsert(
            tmdb_id = Id<TmdbId>(showId),
            name = "Test Show",
            overview = "Overview",
            language = "en",
            year = "2023-01-01",
            ratings = 8.0,
            vote_count = 100,
            genres = listOf("Drama"),
            status = "Returning Series",
            episode_numbers = null,
            season_numbers = null,
            poster_path = null,
            backdrop_path = null,
        )
        return database.tvShowQueries.getShowIdByTmdbId(Id(showId)).executeAsOne().id
    }

    private fun addSeason(seasonId: Long) {
        database.seasonsQueries.upsert(
            id = Id(seasonId),
            show_id = Id(SHOW_ID),
            season_number = 1L,
            episode_count = 10L,
            title = "Season $seasonId",
            overview = "Overview",
            image_url = null,
        )
    }

    private fun addEpisode(episodeId: Long, seasonId: Long) {
        database.episodesQueries.upsert(
            id = Id(episodeId),
            season_id = Id(seasonId),
            show_id = Id(SHOW_ID),
            title = "Episode $episodeId",
            overview = "Overview",
            runtime = 40L,
            vote_count = 10L,
            ratings = 8.0,
            episode_number = 1L,
            image_url = null,
            first_aired = null,
        )
    }

    private companion object {
        private const val SHOW_ID = 1L
        private const val TMDB_ID = 555L
        private const val SECOND_TMDB_ID = 777L
        private const val DISTINCT_TMDB_ID = 909L
        private const val THIRD_TMDB_ID = 1234L
        private const val SEASON_ID = 100L
        private const val SECOND_SEASON_ID = 101L
        private const val EPISODE_ID = 200L
        private const val SECOND_EPISODE_ID = 201L
    }
}

private class EpisodeUploadThrows(
    private val delegate: FakeRatingsRemoteDataSource,
    private val failure: Throwable,
) : RatingsRemoteDataSource by delegate {

    override suspend fun addEpisodeRating(episodeTmdbId: Long, rating: Int): ApiResponse<Unit> =
        throw failure
}

private class RecordingRatingUploads(
    private val delegate: FakeRatingsRemoteDataSource,
) : RatingsRemoteDataSource by delegate {

    private val addedShowTmdbIdsList = mutableListOf<Long>()
    private val removedShowTmdbIdsList = mutableListOf<Long>()
    private val addedSeasonIdsList = mutableListOf<Long>()
    private val removedSeasonIdsList = mutableListOf<Long>()
    private val addedEpisodeIdsList = mutableListOf<Long>()
    private val removedEpisodeIdsList = mutableListOf<Long>()

    val addedShowTmdbIds: List<Long> get() = addedShowTmdbIdsList
    val removedShowTmdbIds: List<Long> get() = removedShowTmdbIdsList
    val addedSeasonIds: List<Long> get() = addedSeasonIdsList
    val removedSeasonIds: List<Long> get() = removedSeasonIdsList
    val addedEpisodeIds: List<Long> get() = addedEpisodeIdsList
    val removedEpisodeIds: List<Long> get() = removedEpisodeIdsList

    override suspend fun addShowRating(tmdbId: Long, rating: Int): ApiResponse<Unit> {
        addedShowTmdbIdsList += tmdbId
        return delegate.addShowRating(tmdbId = tmdbId, rating = rating)
    }

    override suspend fun removeShowRating(tmdbId: Long): ApiResponse<Unit> {
        removedShowTmdbIdsList += tmdbId
        return delegate.removeShowRating(tmdbId)
    }

    override suspend fun addSeasonRating(seasonTmdbId: Long, rating: Int): ApiResponse<Unit> {
        addedSeasonIdsList += seasonTmdbId
        return delegate.addSeasonRating(seasonTmdbId = seasonTmdbId, rating = rating)
    }

    override suspend fun removeSeasonRating(seasonTmdbId: Long): ApiResponse<Unit> {
        removedSeasonIdsList += seasonTmdbId
        return delegate.removeSeasonRating(seasonTmdbId)
    }

    override suspend fun addEpisodeRating(episodeTmdbId: Long, rating: Int): ApiResponse<Unit> {
        addedEpisodeIdsList += episodeTmdbId
        return delegate.addEpisodeRating(episodeTmdbId = episodeTmdbId, rating = rating)
    }

    override suspend fun removeEpisodeRating(episodeTmdbId: Long): ApiResponse<Unit> {
        removedEpisodeIdsList += episodeTmdbId
        return delegate.removeEpisodeRating(episodeTmdbId)
    }
}
