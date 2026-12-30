package com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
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
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvent
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveShowWatchProgressInteractor
import com.thomaskioko.tvmaniac.domain.episode.SyncShowEpisodeWatchesInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.FetchSeasonsEpisodesInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveContinueTrackingInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveSeasonsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowEntry
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.presenter.showdetails.testContinueTrackingResult
import com.thomaskioko.tvmaniac.presenter.showdetails.testSeasonWatchProgress
import com.thomaskioko.tvmaniac.presenter.showdetails.testSeasonsWithProgress
import com.thomaskioko.tvmaniac.presenter.showdetails.testShowWatchProgress
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.seasons.testing.FakeSeasonsRepository
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowSeasonDetailsParam
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant

internal class ShowDetailsSeasonsEpisodesPresenterTest {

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
    fun `should scroll to the first episode given none is watched`() = runTest {
        setWatchedEpisodes()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingScrollIndex shouldBe 0
        }
    }

    @Test
    fun `should scroll to the episode after the last watched one given the first is watched`() = runTest {
        setWatchedEpisodes(1001L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should scroll past a skipped episode given a later one is watched`() = runTest {
        setWatchedEpisodes(1002L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingScrollIndex shouldBe 2
        }
    }

    @Test
    fun `should scroll to the first unwatched episode given the last one is watched`() = runTest {
        setWatchedEpisodes(1001L, 1003L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should scroll to the first episode given all are watched`() = runTest {
        setWatchedEpisodes(1001L, 1002L, 1003L)
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().continueTrackingScrollIndex shouldBe 0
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
    fun `should keep the marked episode with a watched label given an episode is marked`() = runTest {
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { showFirstEpisodeWatched() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.runCurrent()

            val marked = expectMostRecentItem()
            val row = marked.continueTrackingEpisodes.first()
            row.watchedLabel shouldBe "Watched S01E01 · ${row.episodeTitle}"
            row.isWatched shouldBe false
            row.menuItems.shouldBeEmpty()
            marked.continueTrackingScrollIndex shouldBe 0
            marked.watchedEpisodesCount shouldBe testShowWatchProgress.watchedCount

            testDispatcher.scheduler.advanceTimeBy(2_400)
            testDispatcher.scheduler.runCurrent()

            val after = expectMostRecentItem()
            after.continueTrackingEpisodes.first().isWatched shouldBe true
            after.continueTrackingEpisodes.first().watchedLabel.shouldBeNull()
            after.continueTrackingScrollIndex shouldBe 1
        }
    }

    @Test
    fun `should keep the watched label until the save ends given a save longer than the wait`() = runTest {
        val save = CompletableDeferred<Unit>()
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(10_000)

            presenter.state.value.continueTrackingEpisodes.first().watchedLabel.shouldNotBeNull()

            save.complete(Unit)
            testDispatcher.scheduler.runCurrent()

            presenter.state.value.continueTrackingEpisodes.first().watchedLabel.shouldBeNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should mark one episode given the check button is tapped twice in a row`() = runTest {
        var saves = 0
        seasonDetailsRepository.setContinueTrackingResult(testContinueTrackingResult)
        episodeRepository.setMarkEpisodeWatchedBehavior { saves++ }
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(markFirstEpisode)
            testDispatcher.scheduler.advanceTimeBy(150)
            presenter.dispatch(markFirstEpisode)
            presenter.dispatch(
                ShowDetailsEpisodeWatchedLongPressed(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L),
            )
            presenter.dispatch(
                ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(episodeId = 1001L, item = EpisodeMenuItem.MarkSeason),
            )
            testDispatcher.scheduler.runCurrent()

            saves shouldBe 1
            navigator.activatedOverlays.shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not unmark a watched episode given its row is waiting`() = runTest {
        showFirstEpisodeWatched()
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            episodeMarkEvents.emit(EpisodeMarkEvent.Marked(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            presenter.dispatch(ShowDetailsMarkEpisodeUnwatched(showId = SHOW_ID, episodeId = 1001L))
            testDispatcher.scheduler.runCurrent()

            expectMostRecentItem().continueTrackingEpisodes.first().watchedLabel.shouldNotBeNull()
            episodeRepository.lastMarkEpisodeUnwatchedCall.shouldBeNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    private val markFirstEpisode =
        ShowDetailsMarkEpisodeWatched(showId = SHOW_ID, episodeId = 1001L, seasonNumber = 1L, episodeNumber = 1L)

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

    private fun buildPresenter(): ShowDetailsSeasonsEpisodesPresenter =
        ShowDetailsSeasonsEpisodesPresenter(
            componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry().apply { resume() }),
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
                subscriptionManager = FakeSubscriptionManager(),
                followedShowsRepository = followedShowsRepository,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
                localizer = FakeLocalizer(),
                errorToStringMapper = errorToStringMapper,
                logger = FakeLogger(),
                episodeMarkEvents = episodeMarkEvents,
            ),
            localizer = FakeLocalizer(),
            episodeMarkEvents = episodeMarkEvents,
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
