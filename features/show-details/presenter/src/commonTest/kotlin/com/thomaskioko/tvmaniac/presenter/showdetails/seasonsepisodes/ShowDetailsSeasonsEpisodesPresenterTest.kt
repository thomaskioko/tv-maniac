package com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.start
import com.arkivanov.essenty.lifecycle.stop
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.rewatch.testing.FakeRewatchRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveShowWatchProgressInteractor
import com.thomaskioko.tvmaniac.domain.episode.SyncShowEpisodeWatchesInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.WatchAgainInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.FetchSeasonsEpisodesInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveContinueTrackingInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveSeasonsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType.UP_NEXT
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType.WATCHED
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.testContinueTrackingResult
import com.thomaskioko.tvmaniac.presenter.showdetails.testEpisodeDetails
import com.thomaskioko.tvmaniac.presenter.showdetails.testSeasonWatchProgress
import com.thomaskioko.tvmaniac.presenter.showdetails.testSeasonsWithProgress
import com.thomaskioko.tvmaniac.presenter.showdetails.testShowWatchProgress
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.seasondetails.api.model.EpisodeDetails
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsRepository
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowSeasonDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class ShowDetailsSeasonsEpisodesPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val seasonsRepository = FakeSeasonsRepository()
    private val episodeRepository = FakeEpisodeRepository()
    private val rewatchRepository = FakeRewatchRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository()
    private val accountManager = FakeAccountManager()
    private val navigator = FakeNavigator()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val datastoreRepository = FakeDatastoreRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val episodeMarkEvents = DefaultEpisodeMarkEvents()
    private val subscriptionManager = FakeSubscriptionManager()
    private val lifecycle = LifecycleRegistry()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        followedShowsRepository.setEntries(
            listOf(FollowedShowEntry(showId = SHOW_ID, followedAt = Instant.fromEpochMilliseconds(0))),
        )
        followedShowsRepository.setTrackedShowIds(setOf(SHOW_ID))
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map seasons with per season progress given seasons and progress data`() = runTest {
        seasonsRepository.setSeasonsResult(testSeasonsWithProgress)
        episodeRepository.setAllSeasonsWatchProgress(testSeasonWatchProgress)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.seasonsList.size shouldBe 2
            state.numberOfSeasons shouldBe 2
            state.seasonsList[0].watchedCount shouldBe 8
            state.seasonsList[0].totalCount shouldBe 10
            state.seasonsList[1].watchedCount shouldBe 3
            state.seasonsList[1].totalCount shouldBe 12
        }
    }

    @Test
    fun `should reverse seasons given newest season first order`() = runTest {
        seasonsRepository.setSeasonsResult(testSeasonsWithProgress)
        datastoreRepository.saveSeasonSortOrder(SeasonSortOrder.NEWEST_FIRST)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.seasonsList.size shouldBe 2
            state.seasonsList[0].seasonNumber shouldBe 2
            state.seasonsList[1].seasonNumber shouldBe 1
        }
    }

    @Test
    fun `should keep seasons oldest first given default order`() = runTest {
        seasonsRepository.setSeasonsResult(testSeasonsWithProgress)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.seasonsList[0].seasonNumber shouldBe 1
            state.seasonsList[1].seasonNumber shouldBe 2
        }
    }

    @Test
    fun `should expose overall watch progress given progress data`() = runTest {
        episodeRepository.setShowWatchProgress(testShowWatchProgress)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.watchedEpisodesCount shouldBe 5
            state.totalEpisodesCount shouldBe 10
            state.watchProgress shouldBe 0.5f
        }
    }

    @Test
    fun `should map continue tracking episodes and compute scroll index`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingEpisodes.size shouldBe 3
            state.continueTrackingScrollIndex shouldBe 0
        }
    }

    @Test
    fun `should put up next on the first episode given none is watched`() = runTest {
        setWatchedEpisodes()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 0
            state.badgeTypes() shouldBe listOf(UP_NEXT, null, null)
        }
    }

    @Test
    fun `should put up next after the last watched episode given the first is watched`() = runTest {
        setWatchedEpisodes(1001L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 1
            state.badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, null)
        }
    }

    @Test
    fun `should put up next past a skipped episode given a later one is watched`() = runTest {
        setWatchedEpisodes(1002L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 2
            state.badgeTypes() shouldBe listOf(null, WATCHED, UP_NEXT)
        }
    }

    @Test
    fun `should put up next on the first unwatched episode given the last one is watched`() = runTest {
        setWatchedEpisodes(1001L, 1003L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 1
            state.badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, WATCHED)
        }
    }

    @Test
    fun `should show no up next badge given all episodes are watched`() = runTest {
        setWatchedEpisodes(1001L, 1002L, 1003L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 0
            state.badgeTypes() shouldBe listOf(WATCHED, WATCHED, WATCHED)
        }
    }

    @Test
    fun `should show no up next badge given the next episode has not aired`() = runTest {
        setEpisodes(
            testEpisodeDetails.copy(isWatched = true),
            testEpisodeDetails.copy(id = 1002L, episodeNumber = 2L, daysUntilAir = 3, hasAired = false),
            testEpisodeDetails.copy(id = 1003L, episodeNumber = 3L, daysUntilAir = 10, hasAired = false),
        )
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.continueTrackingScrollIndex shouldBe 1
            state.badgeTypes() shouldBe listOf(WATCHED, null, null)
            state.continueTrackingEpisodes.first().badge shouldBe EpisodeCardBadge(type = WATCHED, label = "Watched")
        }
    }

    @Test
    fun `should show the details of the episode on its card given each one is known`() = runTest {
        dateTimeProvider.setFormatDisplayDateResult("Jan 1, 2023")
        setEpisodes(testEpisodeDetails.copy(voteAverage = 8.46))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val card = expectMostRecentItem().continueTrackingEpisodes.single()
            card.badge shouldBe EpisodeCardBadge(type = UP_NEXT, label = "Up Next")
            card.airDate shouldBe "Jan 1, 2023"
            card.overview shouldBe "The first episode"
            card.runtime shouldBe "45m"
            card.rating shouldBe 8.5
            card.isMarkPending shouldBe false
        }
    }

    @Test
    fun `should leave the details off the card given the episode has none`() = runTest {
        dateTimeProvider.setFormatDisplayDateResult("Jan 1, 2023")
        setEpisodes(testEpisodeDetails.copy(overview = "  ", runtime = 0L, voteAverage = 0.0, firstAired = null))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val card = expectMostRecentItem().continueTrackingEpisodes.single()
            card.airDate.shouldBeNull()
            card.overview.shouldBeNull()
            card.runtime.shouldBeNull()
            card.rating.shouldBeNull()
        }
    }

    @Test
    fun `should leave the score off the card given it rounds to zero`() = runTest {
        setEpisodes(testEpisodeDetails.copy(voteAverage = 0.04))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingEpisodes.single().rating.shouldBeNull()
        }
    }

    @Test
    fun `should show the calendar date given the air date has no time`() = runTest {
        dateTimeProvider.setTimeZone(UtcOffset(hours = -8).asTimeZone())
        setEpisodes(testEpisodeDetails.copy(firstAired = Instant.parse("2023-01-10T00:00:00Z").toEpochMilliseconds()))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()

            dateTimeProvider.lastFormattedDate shouldBe LocalDate(2023, 1, 10)
        }
    }

    @Test
    fun `should show the date of the device zone given the episode has an exact air time`() = runTest {
        dateTimeProvider.setTimeZone(UtcOffset(hours = -8).asTimeZone())
        setEpisodes(testEpisodeDetails.copy(firstAired = Instant.parse("2023-01-10T02:00:00Z").toEpochMilliseconds()))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()

            dateTimeProvider.lastFormattedDate shouldBe LocalDate(2023, 1, 9)
        }
    }

    @Test
    fun `should clear continue tracking episodes given null result`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(null)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingEpisodes.shouldBeEmpty()
        }
    }

    @Test
    fun `should set selected season index and navigate given season clicked`() = runTest {
        seasonsRepository.setSeasonsResult(testSeasonsWithProgress)
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(
            ShowDetailsSeasonClicked(
                params = ShowSeasonDetailsParam(
                    showId = SHOW_ID,
                    seasonId = 101L,
                    seasonNumber = 1L,
                    selectedSeasonIndex = 1,
                ),
            ),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.test {
            expectMostRecentItem().selectedSeasonIndex shouldBe 1
        }
        navigator.lastNavigatedRoute.shouldBeInstanceOf<SeasonDetailsRoute>()
    }

    @Test
    fun `should open the episode given a continue tracking card is clicked`() = runTest {
        val presenter = buildPresenter()

        presenter.dispatch(ContinueTrackingEpisodeClicked(episodeId = 2L))

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 2L))
    }

    @Test
    fun `should optimistically flag episode as updating given mark watched dispatched`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            awaitItem().updatingEpisodeIds shouldContain 1001L

            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should open the watch date sheet given the check button is long pressed`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsEpisodeWatchedLongPressed(
                    showId = SHOW_ID,
                    episodeId = 1001L,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.showId shouldBe SHOW_ID
            route.param.episodeId shouldBe 1001L
            route.param.seasonNumber shouldBe 1L
            route.param.episodeNumber shouldBe 1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open the rating sheet given quick rate is on and an episode is marked watched`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
            route.param.id shouldBe 1001L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not open the rating sheet given quick rate is off`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
            navigator.activatedOverlays.shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open the date sheet given a tap while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().continueTrackingEpisodes shouldHaveSize 3

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
            route.param.episodeId shouldBe 1001L
            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should do nothing given a tap and a hold on an episode that left the list`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().continueTrackingEpisodes shouldHaveSize 3

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 9999L, seasonNumber = 1L, episodeNumber = 9L),
            )
            presenter.dispatch(
                ShowDetailsEpisodeWatchedLongPressed(showId = SHOW_ID, episodeId = 9999L, seasonNumber = 1L, episodeNumber = 9L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
            navigator.lastActivatedOverlay.shouldBeNull()
            expectNoEvents()
        }
    }

    @Test
    fun `should clear the mark watched error given the message is shown`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val message = expectMostRecentItem().message.shouldNotBeNull()
            message.message shouldBe "upload failed"

            presenter.clearMessage(message.id, message)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().message.shouldBeNull()
        }
    }

    @Test
    fun `should clear updating flag after mark watched completes`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should optimistically flag episode as updating given mark unwatched dispatched`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()

            presenter.dispatch(ShowDetailsMarkEpisodeUnwatched(showId = SHOW_ID, episodeId = 1001L))
            awaitItem().updatingEpisodeIds shouldContain 1001L

            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should sync only watch status given trakt connects`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val seasonSyncCountBefore = seasonDetailsRepository.getSyncedShowIds().size
            val watchSyncCountBefore = watchedEpisodeSyncRepository.getSyncedShowIds().size

            accountManager.setActiveProvider(SyncProviderSource.TRAKT)
            testDispatcher.scheduler.advanceUntilIdle()

            watchedEpisodeSyncRepository.getSyncedShowIds().size shouldBe watchSyncCountBefore + 1
            watchedEpisodeSyncRepository.wasForceRefreshUsed() shouldBe true
            seasonDetailsRepository.getSyncedShowIds().size shouldBe seasonSyncCountBefore

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should load the watch history once given the saved login is read late`() = runTest {
        accountManager.setStoredLoginsRead(false)
        buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        watchedEpisodeSyncRepository.getSyncedShowIds() shouldBe emptyList()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setStoredLoginsRead(true)
        testDispatcher.scheduler.advanceUntilIdle()

        watchedEpisodeSyncRepository.getSyncedShowIds() shouldBe listOf(SHOW_ID)
        watchedEpisodeSyncRepository.wasForceRefreshUsed() shouldBe false
    }

    @Test
    fun `should show that it refreshes until the seasons load given the saved login is read late`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var hasSeasonLoadStarted = false
        seasonDetailsRepository.setSyncBehavior {
            hasSeasonLoadStarted = true
            gate.await()
        }
        accountManager.setStoredLoginsRead(false)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().isRefreshing shouldBe true

            accountManager.setStoredLoginsRead(true)
            testDispatcher.scheduler.runCurrent()
            hasSeasonLoadStarted shouldBe true
            presenter.state.value.isRefreshing shouldBe true

            gate.complete(Unit)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should not load the watch history given the show is not tracked and the saved login is read late`() = runTest {
        followedShowsRepository.setTrackedShowIds(emptySet())
        accountManager.setStoredLoginsRead(false)
        buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        accountManager.setStoredLoginsRead(true)
        testDispatcher.scheduler.advanceUntilIdle()

        watchedEpisodeSyncRepository.getSyncedShowIds() shouldBe emptyList()
    }

    @Test
    fun `should give each row its menu items given continue tracking episodes`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingEpisodes.first().menuItems.map { it.item }.shouldContainExactly(
                EpisodeMenuItem.MarkWatched,
                EpisodeMenuItem.MarkUpToHere,
                EpisodeMenuItem.MarkSeason,
                EpisodeMenuItem.OpenSeason,
                EpisodeMenuItem.Rate,
                EpisodeMenuItem.StopTracking,
            )
        }
    }

    @Test
    fun `should ask to confirm the episode of the row given mark up to here is chosen`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(episodeId = 1002L, item = EpisodeMenuItem.MarkUpToHere),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            navigator.activatedOverlays.shouldContainExactly(
                MarkConfirmationRoute(
                    MarkConfirmationParam(
                        kind = MarkConfirmationKind.UP_TO_EPISODE,
                        showId = SHOW_ID,
                        episodeId = 1002L,
                        seasonNumber = 1L,
                        episodeNumber = 2L,
                    ),
                ),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should leave the name out of the watched label given the marked episode has none`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        val episodes = testContinueTrackingResult.episodes.map { it.copy(name = "") }.toImmutableList()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult.copy(episodes = episodes))
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.runCurrent()

            expectMostRecentItem().continueTrackingEpisodes.first().watchedLabel shouldBe "Watched S01E01"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should move both badges at once and scroll 800 milliseconds later given an episode is marked in the compact style`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { showFirstEpisodeWatched() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.runCurrent()

            val marked = expectMostRecentItem()
            val card = marked.continueTrackingEpisodes.first()
            card.isWatched shouldBe true
            card.isMarkPending shouldBe true
            card.watchedLabel shouldBe "Watched S01E01 · Pilot"
            card.menuItems.shouldBeEmpty()
            marked.badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, null)
            marked.continueTrackingScrollIndex shouldBe 0
            marked.watchedEpisodesCount shouldBe testShowWatchProgress.watchedCount

            testDispatcher.scheduler.advanceTimeBy(799)
            testDispatcher.scheduler.runCurrent()
            presenter.state.value.continueTrackingScrollIndex shouldBe 0

            testDispatcher.scheduler.advanceTimeBy(1)
            testDispatcher.scheduler.runCurrent()

            val scrolled = expectMostRecentItem()
            scrolled.continueTrackingScrollIndex shouldBe 1
            scrolled.badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, null)
            scrolled.continueTrackingEpisodes.first().isMarkPending shouldBe false
            scrolled.continueTrackingEpisodes.first().watchedLabel.shouldBeNull()
            scrolled.continueTrackingEpisodes.first().menuItems.shouldNotBeEmpty()
        }
    }

    @Test
    fun `should keep the row still until the save ends given a save longer than 800 milliseconds`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior {
            save.await()
            showFirstEpisodeWatched()
        }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(10_000)

            val saving = expectMostRecentItem()
            saving.continueTrackingScrollIndex shouldBe 0
            saving.badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, null)
            saving.continueTrackingEpisodes.first().isMarkPending shouldBe true

            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            val saved = expectMostRecentItem()
            saved.continueTrackingScrollIndex shouldBe 1
            saved.continueTrackingEpisodes.first().isMarkPending shouldBe false
        }
    }

    @Test
    fun `should set the card back at once given the save fails`() = runTest {
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().badgeTypes() shouldBe listOf(WATCHED, UP_NEXT, null)

            save.completeExceptionally(IllegalStateException("Save failed"))
            testDispatcher.scheduler.runCurrent()

            val failed = expectMostRecentItem()
            val card = failed.continueTrackingEpisodes.first()
            card.isWatched shouldBe false
            card.isMarkPending shouldBe false
            card.menuItems.shouldNotBeEmpty()
            failed.badgeTypes() shouldBe listOf(UP_NEXT, null, null)
            failed.continueTrackingScrollIndex shouldBe 0
        }
    }

    @Test
    fun `should mark one episode and never unmark it given the check button is tapped twice`() = runTest {
        var saves = 0
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saves++
            showFirstEpisodeWatched()
        }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(150)
            expectMostRecentItem().continueTrackingEpisodes.first().isWatched shouldBe true

            presenter.dispatch(ShowDetailsMarkEpisodeUnwatched(showId = SHOW_ID, episodeId = 1001L))
            presenter.dispatch(markFirstEpisode)
            presenter.dispatch(
                ShowDetailsEpisodeWatchedLongPressed(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            presenter.dispatch(
                ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(episodeId = 1001L, item = EpisodeMenuItem.MarkSeason),
            )
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()

            saves shouldBe 1
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()
            navigator.activatedOverlays.shouldBeEmpty()
        }
    }

    @Test
    fun `should not unmark a watched episode given its mark is pending`() = runTest {
        showFirstEpisodeWatched()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            episodeMarkEvents.emit(EpisodeMarkEvent.Marked(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            presenter.dispatch(ShowDetailsMarkEpisodeUnwatched(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe true
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()
        }
    }

    @Test
    fun `should not open the episode given its mark is pending`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            episodeMarkEvents.emit(EpisodeMarkEvent.Marked(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            presenter.dispatch(ContinueTrackingEpisodeClicked(episodeId = 1001L))

            navigator.lastNavigatedRoute.shouldBeNull()
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()
        }
    }

    @Test
    fun `should keep the card marked until the list shows it given the date sheet saves slowly`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            testDispatcher.scheduler.advanceTimeBy(10_000)

            val saving = expectMostRecentItem()
            saving.continueTrackingEpisodes.first().isWatched shouldBe true
            saving.continueTrackingEpisodes.first().isMarkPending shouldBe true
            saving.continueTrackingScrollIndex shouldBe 0

            showFirstEpisodeWatched()
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.runCurrent()

            val saved = expectMostRecentItem()
            saved.continueTrackingEpisodes.first().isWatched shouldBe true
            saved.continueTrackingEpisodes.first().isMarkPending shouldBe false
            saved.continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should keep the card marked until the list shows it given the list arrives after the save`() = runTest {
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(1_000)
            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            val saved = expectMostRecentItem()
            saved.updatingEpisodeIds.shouldBeEmpty()
            saved.continueTrackingEpisodes.first().isWatched shouldBe true
            saved.continueTrackingEpisodes.first().isMarkPending shouldBe true
            saved.continueTrackingScrollIndex shouldBe 0

            showFirstEpisodeWatched()
            testDispatcher.scheduler.runCurrent()

            val listed = expectMostRecentItem()
            listed.continueTrackingEpisodes.first().isMarkPending shouldBe false
            listed.continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should set the card back at once given a date sheet save fails after 800 milliseconds`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            testDispatcher.scheduler.advanceTimeBy(1_000)
            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe true

            episodeMarkEvents.emit(EpisodeMarkEvent.Failed(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            val card = expectMostRecentItem().continueTrackingEpisodes.first()
            card.isWatched shouldBe false
            card.isMarkPending shouldBe false
            card.menuItems.shouldNotBeEmpty()
        }
    }

    @Test
    fun `should show the card unwatched given the episode is unmarked elsewhere during the wait`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            testDispatcher.scheduler.runCurrent()
            showFirstEpisodeWatched()
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.runCurrent()
            seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()

            val card = expectMostRecentItem().continueTrackingEpisodes.first()
            card.isWatched shouldBe false
            card.isMarkPending shouldBe false
        }
    }

    @Test
    fun `should release the compact card after 800 milliseconds given a watched episode is marked again`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        showFirstEpisodeWatched()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()

            val released = expectMostRecentItem()
            released.continueTrackingEpisodes.first().isMarkPending shouldBe false
            released.continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should release the compact row after 800 milliseconds given the list no longer holds the marked episode`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            testDispatcher.scheduler.runCurrent()
            setEpisodes(testEpisodeDetails.copy(id = 2001L, seasonNumber = 2L))
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()

            val card = expectMostRecentItem().continueTrackingEpisodes.single()
            card.episodeId shouldBe 2001L
            card.isMarkPending shouldBe false
        }
    }

    @Test
    fun `should move the row to the marked card given the last episode of an unwatched list is marked`() = runTest {
        setWatchedEpisodes()
        episodeRepository.setMarkEpisodeWatchedBehavior { setWatchedEpisodes(1003L) }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1003L, seasonNumber = 1L, episodeNumber = 3L),
            )
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 2

            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 0
        }
    }

    @Test
    fun `should move the row to the last marked card given two episodes are marked within 800 milliseconds`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        var saves = 0
        setWatchedEpisodes()
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saves++
            if (saves == 1) setWatchedEpisodes(1002L) else setWatchedEpisodes(1001L, 1002L)
        }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(
                ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1002L, seasonNumber = 1L, episodeNumber = 2L),
            )
            testDispatcher.scheduler.advanceTimeBy(150)
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 1

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 0

            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 2
        }
    }

    @Test
    fun `should release the card given the stored mark is undone before the list shows it`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior {
            showFirstEpisodeWatched()
            seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceUntilIdle()

            val card = expectMostRecentItem().continueTrackingEpisodes.first()
            card.isWatched shouldBe false
            card.isMarkPending shouldBe false
        }
    }

    @Test
    fun `should keep the card pending until the rewatch is stored given a watched episode is marked again`() = runTest {
        val store = CompletableDeferred<Unit>()
        showFirstEpisodeWatched()
        episodeRepository.setEpisodeById(watchedFirstEpisode)
        rewatchRepository.setAddEpisodeToSessionBehavior { store.await() }
        rewatchRepository.setAddEpisodeToSessionUploadBehavior { awaitCancellation() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val rewatch = launch(testDispatcher) { markFirstEpisodeFromTheDateSheet() }
            testDispatcher.scheduler.advanceTimeBy(10_000)

            val storing = expectMostRecentItem()
            storing.continueTrackingEpisodes.first().isMarkPending shouldBe true
            storing.continueTrackingScrollIndex shouldBe 0

            store.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            val stored = expectMostRecentItem()
            stored.continueTrackingEpisodes.first().isMarkPending shouldBe false
            stored.continueTrackingScrollIndex shouldBe 1
            rewatch.cancel()
        }
    }

    @Test
    fun `should release the card ten seconds after the first list without the mark given a slow save`() = runTest {
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(10_000)
            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()
            testDispatcher.scheduler.advanceTimeBy(9_999)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe true

            testDispatcher.scheduler.advanceTimeBy(1)
            testDispatcher.scheduler.runCurrent()

            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe false
        }
    }

    @Test
    fun `should release the stored card given the save of another card fails`() = runTest {
        setWatchedEpisodes()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            episodeMarkEvents.emit(EpisodeMarkEvent.Marked(showId = SHOW_ID, episodeId = 1002L))
            testDispatcher.scheduler.runCurrent()
            episodeMarkEvents.emit(EpisodeMarkEvent.Failed(showId = SHOW_ID, episodeId = 1001L))
            setWatchedEpisodes(1002L)
            episodeMarkEvents.emit(EpisodeMarkEvent.Saved(showId = SHOW_ID, episodeId = 1002L))
            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()

            val cards = expectMostRecentItem().continueTrackingEpisodes
            cards[0].isWatched shouldBe false
            cards[1].isWatched shouldBe true
            cards[1].isMarkPending shouldBe false
        }
    }

    @Test
    fun `should move the compact row 800 milliseconds after the mark given the rating check has not ended`() = runTest {
        datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.COMPACT)
        datastoreRepository.saveQuickRateEnabled(true)
        subscriptionManager.setAccessUnknown(SubscriptionFeature.QuickRate)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { showFirstEpisodeWatched() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(800)
            testDispatcher.scheduler.runCurrent()

            val moved = expectMostRecentItem()
            moved.continueTrackingScrollIndex shouldBe 1
            moved.continueTrackingEpisodes.first().isMarkPending shouldBe false
        }
    }

    @Test
    fun `should keep the card pending given the viewer leaves and returns while the date sheet saves`() = runTest {
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setEpisodeById(watchedFirstEpisode.copy(is_watched = 0L))
        episodeRepository.setMarkEpisodeWatchedBehavior {
            save.await()
            showFirstEpisodeWatched()
        }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            this@runTest.launch(testDispatcher) { markFirstEpisodeFromTheDateSheet() }
            testDispatcher.scheduler.runCurrent()
            cancelAndIgnoreRemainingEvents()
        }
        lifecycle.stop()
        testDispatcher.scheduler.advanceTimeBy(1_000)
        lifecycle.start()

        presenter.state.test {
            testDispatcher.scheduler.advanceTimeBy(1_000)
            testDispatcher.scheduler.runCurrent()
            val returned = expectMostRecentItem().continueTrackingEpisodes.first()
            returned.isWatched shouldBe true
            returned.isMarkPending shouldBe true

            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            val saved = expectMostRecentItem().continueTrackingEpisodes.first()
            saved.isWatched shouldBe true
            saved.isMarkPending shouldBe false
        }
    }

    @Test
    fun `should keep the card pending until the last rewatch is stored given two rewatches of one episode`() = runTest {
        showFirstEpisodeWatched()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            episodeMarkEvents.emit(firstEpisodeMarked)
            episodeMarkEvents.emit(firstEpisodeMarked)
            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.advanceTimeBy(10_000)
            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe true

            episodeMarkEvents.emit(firstEpisodeSaved)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingEpisodes.first().isMarkPending shouldBe false
        }
    }

    @Test
    fun `should show the detailed style and its label given no style is saved`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.cardStyle shouldBe ShowDetailsCardStyle.Detailed
            state.cardStyleLabel shouldBe FakeLocalizer().getString(StringResourceKey.CdToggleListStyle)
        }
    }

    @Test
    fun `should go through each style and back to the first given the style is toggled three times`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val styles = List(3) {
                presenter.dispatch(ShowDetailsCardStyleToggled)
                testDispatcher.scheduler.advanceUntilIdle()
                expectMostRecentItem().cardStyle
            }

            styles shouldBe listOf(ShowDetailsCardStyle.Compact, ShowDetailsCardStyle.Poster, ShowDetailsCardStyle.Detailed)
        }
    }

    @Test
    fun `should skip no style given the style is toggled again before the first save ends`() = runTest {
        val slowRepository = object : DatastoreRepository by datastoreRepository {
            override suspend fun saveEpisodeCardStyle(style: EpisodeCardStyle) {
                delay(100)
                datastoreRepository.saveEpisodeCardStyle(style)
            }
        }
        val presenter = buildPresenter(datastoreRepository = slowRepository)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(ShowDetailsCardStyleToggled)
            presenter.dispatch(ShowDetailsCardStyleToggled)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cardStyle shouldBe ShowDetailsCardStyle.Poster
        }
    }

    @Test
    fun `should use the wait and the label of the new style given the style is toggled before the mark`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { showFirstEpisodeWatched() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            presenter.dispatch(ShowDetailsCardStyleToggled)
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(799)
            val marked = expectMostRecentItem()
            marked.continueTrackingScrollIndex shouldBe 0
            marked.continueTrackingEpisodes.first().watchedLabel shouldBe "Watched S01E01 · Pilot"

            testDispatcher.scheduler.advanceTimeBy(1)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should show the new style given another screen saves one`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            datastoreRepository.saveEpisodeCardStyle(EpisodeCardStyle.POSTER)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().cardStyle shouldBe ShowDetailsCardStyle.Poster
        }
    }

    @Test
    fun `should show no watched label and move the row after half a second given the detailed style`() = runTest {
        assertMovesAfterHalfASecond(EpisodeCardStyle.DETAILED)
    }

    @Test
    fun `should show no watched label and move the row after half a second given the poster style`() = runTest {
        assertMovesAfterHalfASecond(EpisodeCardStyle.POSTER)
    }

    private suspend fun assertMovesAfterHalfASecond(style: EpisodeCardStyle) {
        datastoreRepository.saveEpisodeCardStyle(style)
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { showFirstEpisodeWatched() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(499)
            val marked = expectMostRecentItem()
            marked.continueTrackingScrollIndex shouldBe 0
            marked.continueTrackingEpisodes.first().isWatched shouldBe true
            marked.continueTrackingEpisodes.first().isMarkPending shouldBe true
            marked.continueTrackingEpisodes.first().watchedLabel.shouldBeNull()

            testDispatcher.scheduler.advanceTimeBy(1)
            testDispatcher.scheduler.runCurrent()
            expectMostRecentItem().continueTrackingScrollIndex shouldBe 1
        }
    }

    private suspend fun markFirstEpisodeFromTheDateSheet() {
        MarkWatchedAtInteractor(
            episodeRepository = episodeRepository,
            rewatchRepository = rewatchRepository,
            watchAgainInteractor = WatchAgainInteractor(rewatchRepository),
            dateTimeProvider = dateTimeProvider,
            episodeMarkEvents = episodeMarkEvents,
        ).executeSync(
            MarkWatchedAtParams(
                target = WatchedDateTarget.EPISODE,
                showId = SHOW_ID,
                episodeId = 1001L,
                seasonNumber = 1L,
                episodeNumber = 1L,
            ),
        )
    }

    private val watchedFirstEpisode = EpisodeById(
        episode_id = Id(1001L),
        season_id = Id(10L),
        show_id = Id(SHOW_ID),
        episode_number = 1L,
        title = "The Pilot",
        overview = "",
        vote_count = 0L,
        ratings = 0.0,
        image_url = null,
        runtime = 45L,
        first_aired = null,
        season_number = 1L,
        show_name = "Loki",
        is_watched = 1L,
        watched_at = null,
    )

    private val markFirstEpisode =
        ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L)

    private val firstEpisodeMarked = EpisodeMarkEvent.Marked(showId = SHOW_ID, episodeId = 1001L)

    private val firstEpisodeSaved = EpisodeMarkEvent.Saved(showId = SHOW_ID, episodeId = 1001L)

    private fun showFirstEpisodeWatched() {
        val episodes = testContinueTrackingResult.episodes
        seasonDetailsRepository.setContinueTrackingResult(
            testContinueTrackingResult.copy(
                episodes = (listOf(episodes.first().copy(isWatched = true)) + episodes.drop(1)).toImmutableList(),
            ),
        )
        episodeRepository.setShowWatchProgress(testShowWatchProgress)
    }

    private fun setWatchedEpisodes(vararg episodeIds: Long) {
        seasonDetailsRepository.setContinueTrackingResult(
            testContinueTrackingResult.copy(
                episodes = testContinueTrackingResult.episodes.map { it.copy(isWatched = it.id in episodeIds) }.toImmutableList(),
            ),
        )
    }

    private fun setEpisodes(vararg episodes: EpisodeDetails) {
        seasonDetailsRepository.setContinueTrackingResult(
            testContinueTrackingResult.copy(episodes = episodes.toList().toImmutableList()),
        )
    }

    private fun ShowDetailsSeasonsEpisodesState.badgeTypes(): List<EpisodeCardBadgeType?> =
        continueTrackingEpisodes.map { it.badge?.type }

    private fun buildPresenter(
        datastoreRepository: DatastoreRepository = this.datastoreRepository,
    ): ShowDetailsSeasonsEpisodesPresenter =
        ShowDetailsSeasonsEpisodesPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle.apply { resume() }),
            showId = SHOW_ID,
            forceRefresh = false,
            observeSeasonsInteractor = ObserveSeasonsInteractor(
                seasonsRepository = seasonsRepository,
                episodeRepository = episodeRepository,
                dispatchers = dispatchers,
            ),
            observeShowWatchProgressInteractor = ObserveShowWatchProgressInteractor(
                episodeRepository = episodeRepository,
            ),
            observeContinueTrackingInteractor = ObserveContinueTrackingInteractor(
                seasonDetailsRepository = seasonDetailsRepository,
                followedShowsRepository = followedShowsRepository,
                dispatchers = dispatchers,
            ),
            fetchSeasonsEpisodesInteractor = FetchSeasonsEpisodesInteractor(
                showDetailsRepository = showDetailsRepository,
                seasonDetailsRepository = seasonDetailsRepository,
                watchedEpisodeSyncRepository = watchedEpisodeSyncRepository,
                followedShowsRepository = followedShowsRepository,
                dispatchers = dispatchers,
            ),
            syncShowEpisodeWatchesInteractor = SyncShowEpisodeWatchesInteractor(
                watchedEpisodeSyncRepository = watchedEpisodeSyncRepository,
                dispatchers = dispatchers,
            ),
            markEpisodeUnwatchedInteractor = MarkEpisodeUnwatchedInteractor(
                episodeRepository = episodeRepository,
                rewatchRepository = rewatchRepository,
            ),
            datastoreRepository = datastoreRepository,
            navigator = navigator,
            accountManager = accountManager,
            errorToStringMapper = errorToStringMapper,
            logger = FakeLogger(),
            episodeTrackingFactory = testEpisodeTrackingFactory(
                navigator = navigator,
                episodeRepository = episodeRepository,
                datastoreRepository = datastoreRepository,
                ratingsRepository = ratingsRepository,
                subscriptionManager = subscriptionManager,
                followedShowsRepository = followedShowsRepository,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
                localizer = FakeLocalizer(),
                errorToStringMapper = errorToStringMapper,
                logger = FakeLogger(),
                episodeMarkEvents = episodeMarkEvents,
            ),
            localizer = FakeLocalizer(),
            dateTimeProvider = dateTimeProvider,
            episodeMarkEvents = episodeMarkEvents,
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
