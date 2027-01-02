package com.thomaskioko.tvmaniac.presentation.upnext

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.continuewatching.testing.FakeContinueWatchingRepository
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.SyncContinueWatchingInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextSortOption
import com.thomaskioko.tvmaniac.domain.episode.DefaultEpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.syncactivity.SyncActivityInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.requestmanager.testing.FakeRequestManagerRepository
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import com.thomaskioko.tvmaniac.syncstate.testing.FakeSyncObserver
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import com.thomaskioko.tvmaniac.upnext.testing.FakeUpNextRepository
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class UpNextPresenterTest : BaseLocalizerTest() {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val appCoroutineScope = CoroutineScope(testDispatcher + SupervisorJob())
    private val episodeRepository = FakeEpisodeRepository()
    private val upNextRepository = FakeUpNextRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()
    private val accountManager = FakeAccountManager()
    private val dateTimeProvider = FakeDateTimeProvider()
    private val logger = FakeLogger()
    private val syncObserver = FakeSyncObserver()
    private val navigator = FakeNavigator()
    private val datastoreRepository = FakeDatastoreRepository()
    private val ratingsRepository = FakeRatingsRepository()
    private val subscriptionManager = FakeSubscriptionManager()
    private val episodeMarkEvents = DefaultEpisodeMarkEvents()
    private val errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should emit initial state with default sort option`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            val initialState = awaitItem()
            initialState.sortOption shouldBe UpNextSortOrder.LAST_WATCHED
            initialState.episodes shouldHaveSize 0
            initialState.isEmpty shouldBe true
        }
    }

    @Test
    fun `should show loading until content is available`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem().showLoading shouldBe true

            upNextRepository.setNextEpisodesForWatchlist(
                listOf(createTestNextEpisode(showId = 1, showName = "Show 1")),
            )

            val loaded = awaitItem()
            loaded.isEmpty shouldBe false
            loaded.showLoading shouldBe false
        }
    }

    @Test
    fun `should display episodes given episodes are available`() = runTest {
        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "Show 1"),
            createTestNextEpisode(showId = 2, showName = "Show 2"),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.episodes shouldHaveSize 2
            state.episodes[0].showName shouldBe "Show 1"
            state.episodes[1].showName shouldBe "Show 2"
            state.isEmpty shouldBe false
        }
    }

    @Test
    fun `should sort episodes by last watched given sort option is LAST_WATCHED`() = runTest {
        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "Old Show", lastWatchedAt = 1000L),
            createTestNextEpisode(showId = 2, showName = "New Show", lastWatchedAt = 2000L),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)
        upNextRepository.setUpNextSortOption(UpNextSortOption.LAST_WATCHED.name)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.sortOption shouldBe UpNextSortOrder.LAST_WATCHED
            state.episodes shouldHaveSize 2
            state.episodes[0].showName shouldBe "New Show"
            state.episodes[1].showName shouldBe "Old Show"
        }
    }

    @Test
    fun `should sort episodes by air date given sort option is AIR_DATE`() = runTest {
        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "Old Episode", firstAired = 1000L),
            createTestNextEpisode(showId = 2, showName = "New Episode", firstAired = 2000L),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)
        upNextRepository.setUpNextSortOption(UpNextSortOption.AIR_DATE.name)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.sortOption shouldBe UpNextSortOrder.AIR_DATE
            state.episodes shouldHaveSize 2
            state.episodes[0].showName shouldBe "New Episode"
            state.episodes[1].showName shouldBe "Old Episode"
        }
    }

    @Test
    fun `should include future episodes given firstAired is after current time`() = runTest {
        dateTimeProvider.setCurrentTimeMillis(5000L)

        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "Aired Show", firstAired = 3000L),
            createTestNextEpisode(showId = 2, showName = "Future Show", firstAired = 10000L),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.episodes shouldHaveSize 2
            state.episodes[0].showName shouldBe "Aired Show"
            state.episodes[1].showName shouldBe "Future Show"
        }
    }

    @Test
    fun `should include episodes given firstAired is null`() = runTest {
        dateTimeProvider.setCurrentTimeMillis(5000L)

        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "No Air Date", firstAired = null),
            createTestNextEpisode(showId = 2, showName = "Aired Show", firstAired = 3000L),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.episodes shouldHaveSize 2
        }
    }

    @Test
    fun `should update sort option given ChangeSortOption action is dispatched`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(emptyList())

        val presenter = createPresenter()

        presenter.state.test {
            awaitItem().sortOption shouldBe UpNextSortOrder.LAST_WATCHED

            presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.AIR_DATE))
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem()
            updatedState.sortOption shouldBe UpNextSortOrder.AIR_DATE
        }
    }

    @Test
    fun `should record mark watched call given MarkWatched action is dispatched`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(
                showId = 123L,
                episodeId = 456L,
                seasonNumber = 1L,
                episodeNumber = 5L,
            ),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val call = episodeRepository.lastMarkEpisodeWatchedCall
        call?.showId shouldBe 123L
        call?.episodeId shouldBe 456L
        call?.seasonNumber shouldBe 1L
        call?.episodeNumber shouldBe 5L
    }

    @Test
    fun `should open the watch date sheet given the check button is long pressed`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatchedLongPressed(showId = 123L, episodeId = 456L, seasonNumber = 1L, episodeNumber = 5L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
        route.param.showId shouldBe 123L
        route.param.episodeId shouldBe 456L
        route.param.seasonNumber shouldBe 1L
        route.param.episodeNumber shouldBe 5L
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should open the date sheet given a tap while custom watch date is on`() = runTest {
        datastoreRepository.saveCustomWatchDateEnabled(true)
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(showId = 123L, episodeId = 456L, seasonNumber = 1L, episodeNumber = 5L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>()
        route.param.episodeId shouldBe 456L
        route.param.episodeNumber shouldBe 5L
        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
    }

    @Test
    fun `should do nothing given a tap and a hold on an episode that left the list`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(showId = 123L, episodeId = 999L, seasonNumber = 1L, episodeNumber = 6L),
        )
        presenter.dispatch(
            MarkWatchedLongPressed(showId = 123L, episodeId = 999L, seasonNumber = 1L, episodeNumber = 6L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should clear the mark watched error given the message is shown`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("upload failed") }
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(showId = 123L, episodeId = 456L, seasonNumber = 1L, episodeNumber = 5L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val message = presenter.state.value.message.shouldNotBeNull()
        message.message shouldBe "upload failed"

        presenter.dispatch(UpNextMessageShown(id = message.id))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.message.shouldBeNull()
    }

    @Test
    fun `should go back given the back button is clicked`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(UpNextBackClicked)

        navigator.navigateBackCount shouldBe 1
    }

    @Test
    fun `should open the rating sheet given quick rate is on and an episode is marked watched`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(showId = 123L, episodeId = 456L, seasonNumber = 1L, episodeNumber = 5L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val route = navigator.lastActivatedOverlay.shouldBeInstanceOf<RatingSheetRoute>()
        route.param.id shouldBe 456L
    }

    @Test
    fun `should not open the rating sheet given quick rate is off`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 123, showName = "Show", episodeId = 456))

        presenter.dispatch(
            MarkWatched(showId = 123L, episodeId = 456L, seasonNumber = 1L, episodeNumber = 5L),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        episodeRepository.lastMarkEpisodeWatchedCall.shouldNotBeNull()
        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should open the episode given an Up Next row is clicked`() = runTest {
        val presenter = createPresenter()

        presenter.dispatch(UpNextEpisodeClicked(episodeId = 9991L))

        navigator.lastNavigatedRoute shouldBe EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = 9991L))
    }

    @Test
    fun `should navigate to show details given OpenShow action is dispatched`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()

            presenter.dispatch(OpenShow(showId = 999L))

            navigator.lastNavigatedRoute shouldBe ShowDetailsRoute(
                ShowDetailsParam(showId = 999L),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should remove episode from list given episode is marked as watched`() = runTest {
        val episode1 = createTestNextEpisode(showId = 1, showName = "Show 1")
        val episode2 = createTestNextEpisode(showId = 2, showName = "Show 2")
        upNextRepository.setNextEpisodesForWatchlist(listOf(episode1, episode2))

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)

            val initialState = awaitItem()
            initialState.episodes shouldHaveSize 2
            initialState.episodes.any { it.showId == 1L } shouldBe true
            initialState.episodes.any { it.showId == 2L } shouldBe true

            presenter.dispatch(
                MarkWatched(
                    showId = episode1.showId,
                    episodeId = 100L,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            upNextRepository.setNextEpisodesForWatchlist(listOf(episode2))
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = expectMostRecentItem()
            updatedState.episodes shouldHaveSize 1
            updatedState.episodes.any { it.showId == 1L } shouldBe false
            updatedState.episodes.any { it.showId == 2L } shouldBe true
            updatedState.updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should populate updatingEpisodeIds while mark watched is in flight`() = runTest {
        val episode = createTestNextEpisode(showId = 1, showName = "Show 1")
        upNextRepository.setNextEpisodesForWatchlist(listOf(episode))

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val initial = awaitItem()
            initial.updatingEpisodeIds.shouldBeEmpty()

            presenter.dispatch(
                MarkWatched(
                    showId = episode.showId,
                    episodeId = 100L,
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                ),
            )

            val inFlight = awaitItem()
            inFlight.updatingEpisodeIds shouldContain 100L

            testDispatcher.scheduler.advanceUntilIdle()
            val settled = expectMostRecentItem()
            settled.updatingEpisodeIds.shouldBeEmpty()
        }
    }

    @Test
    fun `should map all episode fields to ui model correctly`() = runTest {
        val episode = NextEpisodeWithShow(
            showId = 84L,
            episodeId = 100L,
            episodeName = "Pilot",
            seasonId = 10L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            runtime = 60L,
            stillPath = "/still.jpg",
            overview = "A great episode",
            showName = "Test Show",
            showPoster = "/poster.jpg",
            showStatus = "Returning Series",
            showYear = "2025",
            firstAired = 1000L,
            lastWatchedAt = 2000L,
            seasonCount = 5L,
            episodeCount = 12L,
            watchedCount = 8L,
            totalCount = 60L,
            remainingCount = 52L,
        )
        upNextRepository.setNextEpisodesForWatchlist(listOf(episode))

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)
            val state = awaitItem()
            state.episodes shouldHaveSize 1

            val uiModel = state.episodes[0]
            uiModel.showId shouldBe 84L
            uiModel.episodeId shouldBe 100L
            uiModel.episodeName shouldBe "Pilot"
            uiModel.seasonId shouldBe 10L
            uiModel.seasonNumber shouldBe 1L
            uiModel.episodeNumber shouldBe 1L
            uiModel.runtime shouldBe 60L
            uiModel.formattedRuntime shouldBe "1h"
            uiModel.imageUrl shouldBe "/poster.jpg"
            uiModel.overview shouldBe "A great episode"
            uiModel.showName shouldBe "Test Show"
            uiModel.showStatus shouldBe "Returning Series"
            uiModel.showYear shouldBe "2025"
            uiModel.firstAired shouldBe 1000L
            uiModel.seasonCount shouldBe 5L
            uiModel.episodeCount shouldBe 12L
            uiModel.watchedCount shouldBe 8L
            uiModel.totalCount shouldBe 60L
        }
    }

    @Test
    fun `should refresh data given auth state changes to logged in`() = runTest {
        val episodes = listOf(
            createTestNextEpisode(showId = 1, showName = "Show 1"),
        )
        upNextRepository.setNextEpisodesForWatchlist(episodes)

        val presenter = createPresenter()

        presenter.state.test {
            skipItems(1)

            val state = awaitItem()
            state.episodes shouldHaveSize 1

            accountManager.setActiveProvider(SyncProviderSource.TRAKT)
            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not crash given RefreshUpNext action is dispatched`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(emptyList())
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()

            presenter.dispatch(RefreshUpNext)
            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show loading given sync in progress and no episodes`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(emptyList())
        syncObserver.setSyncing(true)

        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.isSyncing shouldBe true
            state.isEmpty shouldBe true
            state.showLoading shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not show loading given sync in progress and episodes present`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(
            listOf(createTestNextEpisode(showId = 1, showName = "Show 1")),
        )
        syncObserver.setSyncing(true)

        val presenter = createPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            state.isSyncing shouldBe true
            state.isEmpty shouldBe false
            state.showLoading shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show the Progress loading indicator given sync in progress and episodes present`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(
            listOf(createTestNextEpisode(showId = 1, showName = "Show 1")),
        )
        syncObserver.setSyncing(true)

        val presenter = createPresenter()

        presenter.showLoadingIndicator.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() shouldBe true
        }
    }

    @Test
    fun `should show the Progress loading indicator given no episodes have loaded yet`() = runTest {
        syncObserver.setSyncing(false)

        val presenter = createPresenter()

        presenter.showLoadingIndicator.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should hide the Progress loading indicator given sync finishes`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(
            listOf(createTestNextEpisode(showId = 1, showName = "Show 1")),
        )
        syncObserver.setSyncing(true)

        val presenter = createPresenter()

        presenter.showLoadingIndicator.test {
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem() shouldBe true

            syncObserver.setSyncing(false)
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem() shouldBe false
        }
    }

    @Test
    fun `should give each row its menu items given an up next episode`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))

        presenter.state.value.episodes.single().menuItems.map { it.item }.shouldContainExactly(
            EpisodeMenuItem.MarkWatched,
            EpisodeMenuItem.MarkUpToHere,
            EpisodeMenuItem.MarkSeason,
            EpisodeMenuItem.OpenShow,
            EpisodeMenuItem.OpenSeason,
            EpisodeMenuItem.Rate,
            EpisodeMenuItem.StopTracking,
        )
    }

    @Test
    fun `should ask to confirm the episode of the row given mark up to here is chosen`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1", episodeId = 100))

        presenter.dispatch(UpNextAction.EpisodeMenuItemClicked(episodeId = 100, item = EpisodeMenuItem.MarkUpToHere))

        navigator.activatedOverlays.shouldContainExactly(
            MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = MarkConfirmationKind.UP_TO_EPISODE,
                    showId = 1,
                    episodeId = 100,
                    seasonNumber = 1,
                    episodeNumber = 1,
                ),
            ),
        )
    }

    @Test
    fun `should keep the marked row with a watched label given an episode is marked`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(nextEpisode) }

        tapCheck(presenter)
        syncObserver.setSyncing(true)
        testDispatcher.scheduler.runCurrent()

        val marked = presenter.state.value.episodes.single()
        marked.episodeId shouldBe 100L
        marked.watchedLabel shouldBe "Watched S01E01 · Episode 1"
        marked.menuItems.shouldBeEmpty()
        presenter.state.value.isSyncing shouldBe true
        presenter.state.value.updatingEpisodeIds.shouldBeEmpty()

        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        val next = presenter.state.value.episodes.single()
        next.episodeId shouldBe 101L
        next.watchedLabel.shouldBeNull()
    }

    @Test
    fun `should leave the name out of the watched label given the episode has none`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1").copy(episodeName = null))

        tapCheck(presenter)

        presenter.state.value.episodes.single().watchedLabel shouldBe "Watched S01E01"
    }

    @Test
    fun `should mark one episode given the check button is tapped twice in a row`() = runTest {
        var saves = 0
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior {
            saves++
            showEpisodes(nextEpisode)
        }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(150)
        tapCheck(presenter)

        saves shouldBe 1
    }

    @Test
    fun `should keep the watched label until the save ends given a save longer than the wait`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior {
            save.await()
            showEpisodes(nextEpisode)
        }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(10_000)

        presenter.state.value.episodes.single().watchedLabel.shouldNotBeNull()

        save.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        val row = presenter.state.value.episodes.single()
        row.episodeId shouldBe 101L
        row.watchedLabel.shouldBeNull()
    }

    @Test
    fun `should ignore a hold and a menu item given the row is waiting`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        tapCheck(presenter)

        presenter.dispatch(MarkWatchedLongPressed(showId = 1, episodeId = 100, seasonNumber = 1, episodeNumber = 1))
        presenter.dispatch(UpNextAction.EpisodeMenuItemClicked(episodeId = 100, item = EpisodeMenuItem.MarkSeason))
        testDispatcher.scheduler.runCurrent()

        navigator.activatedOverlays.shouldBeEmpty()
    }

    @Test
    fun `should show the newest list and the error given the save fails`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior {
            showEpisodes(nextEpisode)
            throw IllegalStateException("save failed")
        }

        tapCheck(presenter)

        val row = presenter.state.value.episodes.single()
        row.episodeId shouldBe 101L
        row.watchedLabel.shouldBeNull()
        presenter.state.value.message?.message shouldBe "save failed"
    }

    @Test
    fun `should show the new sort order at once given a row is waiting`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(nextEpisode) }
        tapCheck(presenter)

        presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.AIR_DATE))
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.sortOption shouldBe UpNextSortOrder.AIR_DATE
        presenter.state.value.episodes.single().episodeId shouldBe 101L
        presenter.state.value.episodes.single().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should keep the watched label until the list drops the episode given the list arrives after a slow save`() = runTest {
        val save = CompletableDeferred<Unit>()
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior { save.await() }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(1_000)
        save.complete(Unit)
        testDispatcher.scheduler.advanceTimeBy(9_000)
        presenter.state.value.episodes.single().watchedLabel.shouldNotBeNull()

        showEpisodes(nextEpisode)
        testDispatcher.scheduler.runCurrent()
        presenter.state.value.episodes.single().episodeId shouldBe 101L
        presenter.state.value.episodes.single().watchedLabel.shouldBeNull()
    }

    @Test
    fun `should show the next episode after 800 milliseconds given the rating check has not ended`() = runTest {
        datastoreRepository.saveQuickRateEnabled(true)
        subscriptionManager.setAccessUnknown(SubscriptionFeature.QuickRate)
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show 1"))
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(nextEpisode) }

        tapCheck(presenter)
        testDispatcher.scheduler.advanceTimeBy(800)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.updatingEpisodeIds shouldBe setOf(100L)
        presenter.state.value.episodes.single().episodeId shouldBe 101L
    }

    @Test
    fun `should label only the first episode of a later season as a new season`() = runTest {
        val presenter = showOnScreen(
            createTestNextEpisode(showId = 1, showName = "S02E01", seasonNumber = 2, episodeNumber = 1),
            createTestNextEpisode(showId = 2, showName = "S01E01", seasonNumber = 1, episodeNumber = 1),
            createTestNextEpisode(showId = 3, showName = "S02E02", seasonNumber = 2, episodeNumber = 2),
        )

        presenter.state.value.episodes.filter { it.isNewSeason }.map { it.showName }.shouldContainExactly("S02E01")
    }

    @Test
    fun `should count from the remaining episodes given the watched count is different`() = runTest {
        val presenter = showOnScreen(
            createTestNextEpisode(showId = 1, showName = "Show", remainingCount = 27, remainingRuntime = 1058),
        )

        val row = presenter.state.value.episodes.single()
        row.remainingEpisodes shouldBe 27L
        row.watchedCount shouldBe 3L
        row.timeLeft shouldBe "17h 38m left"
    }

    @Test
    fun `should leave out the time left given no remaining episode has a runtime`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Show", remainingCount = 2, remainingRuntime = 0))

        presenter.state.value.episodes.single().timeLeft shouldBe null
    }

    @Test
    fun `should describe the whole row for a screen reader`() = runTest {
        val presenter = showOnScreen(
            createTestNextEpisode(
                showId = 1,
                showName = "Show",
                seasonNumber = 2,
                episodeName = "Pilot",
                remainingCount = 27,
                remainingRuntime = 1058,
            ),
            createTestNextEpisode(showId = 2, showName = "Other", episodeName = " ", remainingCount = 30, remainingRuntime = 60),
            createTestNextEpisode(showId = 3, showName = "Third", episodeName = "Finale", remainingCount = 1),
        )

        presenter.state.value.episodes.map { it.episodeName }.shouldContainExactly("Pilot", null, "Finale")
        presenter.state.value.episodes.map { it.contentDescription }.shouldContainExactly(
            "Show, S02E01, New Season, Pilot, 3 of 30 episodes watched, 17 hours 38 minutes left",
            "Other, S01E01, 0 of 30 episodes watched, 1 hour left",
            "Third, S01E01, Finale, 29 of 30 episodes watched",
        )
    }

    @Test
    fun `should keep unstarted shows apart from the started ones given both are tracked`() = runTest {
        val presenter = showOnScreen(
            createTestNextEpisode(showId = 1, showName = "Unstarted", lastWatchedAt = 3000L, isStarted = false),
            createTestNextEpisode(showId = 2, showName = "Started", lastWatchedAt = 1000L),
        )

        presenter.state.value.episodes.map { it.showName }.shouldContainExactly("Started")
        presenter.state.value.startWatching.map { it.showName }.shouldContainExactly("Unstarted")
    }

    @Test
    fun `should sort each group given the sort option changes`() = runTest {
        val presenter = showOnScreen(
            createTestNextEpisode(showId = 4, showName = "Unstarted B", lastWatchedAt = 1000L, firstAired = 20L, isStarted = false),
            createTestNextEpisode(showId = 2, showName = "Started B", lastWatchedAt = 1000L, firstAired = 20L),
            createTestNextEpisode(showId = 3, showName = "Unstarted A", lastWatchedAt = 2000L, firstAired = 10L, isStarted = false),
            createTestNextEpisode(showId = 1, showName = "Started A", lastWatchedAt = 2000L, firstAired = 10L),
        )

        presenter.state.value.episodes.map { it.showName }.shouldContainExactly("Started A", "Started B")
        presenter.state.value.startWatching.map { it.showName }.shouldContainExactly("Unstarted A", "Unstarted B")

        presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.AIR_DATE))
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.episodes.map { it.showName }.shouldContainExactly("Started B", "Started A")
        presenter.state.value.startWatching.map { it.showName }.shouldContainExactly("Unstarted B", "Unstarted A")
    }

    @Test
    fun `should not be empty given only unstarted shows are tracked`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Unstarted", isStarted = false))

        presenter.state.value.episodes.shouldBeEmpty()
        presenter.state.value.isEmpty shouldBe false
    }

    @Test
    fun `should open the watch date sheet given a hold on the check button of an unstarted show`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Unstarted", isStarted = false))

        presenter.dispatch(MarkWatchedLongPressed(showId = 1, episodeId = 100, seasonNumber = 1, episodeNumber = 1))

        navigator.lastActivatedOverlay.shouldBeInstanceOf<WatchDateSelectionRoute>().param.episodeId shouldBe 100L
    }

    @Test
    fun `should ask to confirm the season given the menu of an unstarted show`() = runTest {
        val presenter = showOnScreen(createTestNextEpisode(showId = 1, showName = "Unstarted", isStarted = false))

        val item = presenter.state.value.startWatching.single().menuItems.map { it.item }.single { it == EpisodeMenuItem.MarkSeason }

        presenter.dispatch(UpNextAction.EpisodeMenuItemClicked(episodeId = 100, item = item))
        testDispatcher.scheduler.runCurrent()

        val confirmation = navigator.lastActivatedOverlay.shouldBeInstanceOf<MarkConfirmationRoute>().param
        confirmation.episodeId shouldBe 100L
        confirmation.kind shouldBe MarkConfirmationKind.SEASON
    }

    @Test
    fun `should show the next episode in the same group given the first episode of an unstarted show is marked`() = runTest {
        val first = unstartedShow(showId = 1)
        val presenter = showOnScreen(first, unstartedShow(showId = 2), startedShow(showId = 3, lastWatchedAt = 1000L))

        markAndShow(
            presenter,
            showId = 2,
            episodeId = 200,
            first,
            startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 201),
            startedShow(3, 1000L),
        )

        presenter.state.value.startWatching.map { it.episodeId }.shouldContainExactly(100L, 201L)
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(300L)
    }

    @Test
    fun `should show the next episode in the same place given two shows are marked`() = runTest {
        val presenter = showThreeAndMark(showId = 2)

        markAndShow(
            presenter,
            showId = 3,
            episodeId = 300,
            startedShow(1, 3000L),
            startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 201),
            startedShow(showId = 3, lastWatchedAt = 9500L, episodeId = 301),
        )

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 301L)
    }

    @Test
    fun `should keep the order after a mark given another show is watched on another device`() = runTest {
        val presenter = showThreeAndMark(showId = 2)

        showEpisodes(
            startedShow(1, 3000L),
            startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 201),
            startedShow(showId = 3, lastWatchedAt = 9500L, episodeId = 301),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 301L)
    }

    @Test
    fun `should keep the group of each show after a mark given one is started on another device`() = runTest {
        val presenter = showOnScreen(unstartedShow(showId = 1), unstartedShow(showId = 2), startedShow(3, 1000L))
        val marked = startedShow(showId = 3, lastWatchedAt = 8000L, episodeId = 301)
        markAndShow(presenter, showId = 3, episodeId = 300, marked, unstartedShow(showId = 1), unstartedShow(showId = 2))

        showEpisodes(marked, startedShow(showId = 1, lastWatchedAt = 9000L, episodeId = 101), unstartedShow(showId = 2))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.startWatching.map { it.episodeId }.shouldContainExactly(101L, 200L)
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(301L)
    }

    @Test
    fun `should sort the list again given a refresh right after a mark from the menu`() = runTest {
        val presenter = showThreeAndMark(showId = 2)

        presenter.dispatch(UpNextAction.EpisodeMenuItemClicked(episodeId = 300, item = EpisodeMenuItem.MarkSeason))
        presenter.dispatch(RefreshUpNext)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(201L, 100L, 300L)
    }

    @Test
    fun `should sort the list at once given nothing is marked`() = runTest {
        val presenter = showOnScreen(startedShow(1, 3000L), startedShow(2, 2000L))

        showEpisodes(startedShow(1, 3000L), startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 201))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(201L, 100L)
    }

    @Test
    fun `should close the gap given the show above the marked one leaves`() = runTest {
        val presenter = showThreeAndMark(showId = 3)

        showEpisodes(startedShow(1, 3000L), startedShow(showId = 3, lastWatchedAt = 9000L, episodeId = 301))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 301L)
    }

    @Test
    fun `should sort the list again given a refresh`() = runTest {
        val presenter = showThreeAndMark(showId = 2)
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)

        presenter.dispatch(RefreshUpNext)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(201L, 100L, 300L)
    }

    @Test
    fun `should sort the list after the watched label given a refresh while it shows`() = runTest {
        val presenter = showOnScreen(unstartedShow(showId = 1), startedShow(showId = 2, lastWatchedAt = 2000L))
        markAndShow(
            presenter,
            showId = 1,
            episodeId = 100,
            startedShow(showId = 1, lastWatchedAt = 9000L, episodeId = 101),
            startedShow(2, 2000L),
        )
        episodeRepository.setMarkEpisodeWatchedBehavior {
            showEpisodes(startedShow(showId = 1, lastWatchedAt = 9500L, episodeId = 102), startedShow(2, 2000L))
        }
        presenter.dispatch(MarkWatched(showId = 1, episodeId = 101, seasonNumber = 1, episodeNumber = 1))
        testDispatcher.scheduler.runCurrent()

        presenter.dispatch(RefreshUpNext)
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.startWatching.single().watchedLabel shouldBe "Watched S01E01 · Episode 1"

        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.startWatching.shouldBeEmpty()
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(102L, 200L)
    }

    @Test
    fun `should keep the order of the watched labels given a refresh and then another mark`() = runTest {
        val presenter = showThreeAndMark(showId = 2)
        episodeRepository.setMarkEpisodeWatchedBehavior { }
        presenter.dispatch(MarkWatched(showId = 2, episodeId = 201, seasonNumber = 1, episodeNumber = 1))
        testDispatcher.scheduler.runCurrent()
        presenter.dispatch(RefreshUpNext)
        testDispatcher.scheduler.runCurrent()

        presenter.dispatch(MarkWatched(showId = 1, episodeId = 100, seasonNumber = 1, episodeNumber = 1))
        testDispatcher.scheduler.runCurrent()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)
        presenter.state.value.episodes.count { it.watchedLabel != null } shouldBe 2

        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)
    }

    @Test
    fun `should keep the order after a mark given an account connects`() = runTest {
        val presenter = showThreeAndMark(showId = 2)

        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)
    }

    @Test
    fun `should sort the list again given the sort option changes`() = runTest {
        val presenter = showThreeAndMark(showId = 2)
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)

        presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.AIR_DATE))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(300L, 201L, 100L)

        presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.LAST_WATCHED))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(201L, 100L, 300L)

        showEpisodes(
            startedShow(1, 3000L),
            startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 201),
            startedShow(showId = 3, lastWatchedAt = 9500L, episodeId = 301),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(301L, 201L, 100L)
    }

    @Test
    fun `should move the marked show to the started ones given the sort option changes`() = runTest {
        val presenter = showOnScreen(unstartedShow(showId = 1), startedShow(showId = 2, lastWatchedAt = 2000L))
        markAndShow(
            presenter,
            showId = 1,
            episodeId = 100,
            startedShow(showId = 1, lastWatchedAt = 9000L, episodeId = 101),
            startedShow(2, 2000L),
        )
        presenter.state.value.startWatching.map { it.episodeId }.shouldContainExactly(101L)

        presenter.dispatch(UpNextChangeSortOption(UpNextSortOrder.AIR_DATE))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.startWatching.shouldBeEmpty()
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(200L, 101L)
    }

    @Test
    fun `should sort the list again given the viewer leaves and comes back`() = runTest {
        val presenter = showThreeAndMark(showId = 2)
        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(100L, 201L, 300L)

        lifecycle.stop()
        testDispatcher.scheduler.advanceUntilIdle()
        lifecycle.resume()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.episodes.map { it.episodeId }.shouldContainExactly(201L, 100L, 300L)
    }

    @Test
    fun `should keep the order given the season is marked from the menu of a row`() = runTest {
        showTwoAndWatchTheLast(menuItem = EpisodeMenuItem.MarkSeason).shouldContainExactly(100L, 210L)
    }

    @Test
    fun `should keep the order given the show is marked up to an episode from the menu of a row`() = runTest {
        showTwoAndWatchTheLast(menuItem = EpisodeMenuItem.MarkUpToHere).shouldContainExactly(100L, 210L)
    }

    @Test
    fun `should sort the list at once given a menu item that marks nothing`() = runTest {
        showTwoAndWatchTheLast(menuItem = EpisodeMenuItem.OpenShow).shouldContainExactly(210L, 100L)
    }

    private fun showTwoAndWatchTheLast(menuItem: EpisodeMenuItem): List<Long?> {
        val presenter = showOnScreen(startedShow(1, 3000L), startedShow(2, 2000L))
        presenter.dispatch(UpNextAction.EpisodeMenuItemClicked(episodeId = 200, item = menuItem))
        showEpisodes(startedShow(1, 3000L), startedShow(showId = 2, lastWatchedAt = 9000L, episodeId = 210))
        testDispatcher.scheduler.advanceUntilIdle()
        return presenter.state.value.episodes.map { it.episodeId }
    }

    private fun startedShow(showId: Long, lastWatchedAt: Long, episodeId: Long = showId * 100): NextEpisodeWithShow =
        createTestNextEpisode(
            showId = showId,
            showName = "Show $showId",
            lastWatchedAt = lastWatchedAt,
            firstAired = showId,
            episodeId = episodeId,
        )

    private fun unstartedShow(showId: Long): NextEpisodeWithShow =
        createTestNextEpisode(showId = showId, showName = "Show $showId", isStarted = false)

    private fun markAndShow(presenter: UpNextPresenter, showId: Long, episodeId: Long, vararg episodes: NextEpisodeWithShow) {
        episodeRepository.setMarkEpisodeWatchedBehavior { showEpisodes(*episodes) }
        presenter.dispatch(MarkWatched(showId = showId, episodeId = episodeId, seasonNumber = 1, episodeNumber = 1))
        testDispatcher.scheduler.advanceUntilIdle()
    }

    private fun showThreeAndMark(showId: Long): UpNextPresenter {
        val shows = listOf(startedShow(1, 3000L), startedShow(2, 2000L), startedShow(3, 1000L))
        val presenter = showOnScreen(*shows.toTypedArray())
        val next = shows.map {
            if (it.showId == showId) startedShow(showId = showId, lastWatchedAt = 9000L, episodeId = showId * 100 + 1) else it
        }
        markAndShow(presenter, showId, episodeId = showId * 100, *next.toTypedArray())
        return presenter
    }

    private val nextEpisode = createTestNextEpisode(showId = 1, showName = "Show 1", episodeId = 101)

    private fun showEpisodes(vararg episodes: NextEpisodeWithShow) {
        upNextRepository.setNextEpisodesForWatchlist(episodes.toList())
    }

    private fun tapCheck(presenter: UpNextPresenter) {
        val row = presenter.state.value.episodes.single()
        presenter.dispatch(
            MarkWatched(
                showId = row.showId,
                episodeId = requireNotNull(row.episodeId),
                seasonNumber = requireNotNull(row.seasonNumber),
                episodeNumber = requireNotNull(row.episodeNumber),
            ),
        )
        testDispatcher.scheduler.runCurrent()
    }

    private fun showOnScreen(vararg episodes: NextEpisodeWithShow): UpNextPresenter {
        upNextRepository.setNextEpisodesForWatchlist(episodes.toList())
        val presenter = createPresenter()
        lifecycle.resume()
        testDispatcher.scheduler.advanceUntilIdle()
        return presenter
    }

    private fun createPresenter(): UpNextPresenter {
        val observeUpNextInteractor = ObserveUpNextInteractor(
            repository = upNextRepository,
        )

        val dispatchers = AppCoroutineDispatchers(
            main = testDispatcher,
            io = testDispatcher,
            computation = testDispatcher,
            databaseWrite = testDispatcher,
            databaseRead = testDispatcher,
        )

        val syncContinueWatchingInteractor = SyncContinueWatchingInteractor(
            syncActivityInteractor = SyncActivityInteractor(
                traktActivityRepository = FakeTraktActivityRepository(),
                dispatchers = dispatchers,
            ),
            continueWatchingRepository = FakeContinueWatchingRepository(),
            syncShowMetadataInteractor = SyncShowMetadataInteractor(
                showDetailsRepository = FakeShowDetailsRepository(),
                seasonDetailsRepository = FakeSeasonDetailsRepository(),
                watchProviderRepository = FakeWatchProviderRepository(),
                dispatchers = dispatchers,
            ),
            showMetadataSyncHelper = ShowMetadataSyncHelper(episodeRepository),
            watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository(),
            activeProviderFeatures = { FakeProviderFeatures(supportsContinueWatchingFetch = true) },
            requestManagerRepository = FakeRequestManagerRepository(initialRequestValid = false),
            dispatchers = dispatchers,
            logger = logger,
            accountManager = accountManager,
        )

        return UpNextPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            navigator = navigator,
            observeUpNextInteractor = observeUpNextInteractor,
            syncContinueWatchingInteractor = syncContinueWatchingInteractor,
            upNextRepository = upNextRepository,
            unfollowShowInteractor = UnfollowShowInteractor(
                followedShowsRepository = followedShowsRepository,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = appCoroutineScope),
            ),
            accountManager = accountManager,
            errorToStringMapper = errorToStringMapper,
            logger = logger,
            syncObserver = syncObserver,
            localizer = FakeLocalizer(),
            episodeMarkEvents = episodeMarkEvents,
            episodeTrackingFactory = testEpisodeTrackingFactory(
                navigator = navigator,
                episodeRepository = episodeRepository,
                datastoreRepository = datastoreRepository,
                ratingsRepository = ratingsRepository,
                subscriptionManager = subscriptionManager,
                followedShowsRepository = followedShowsRepository,
                libraryRepository = FakeLibraryRepository(),
                appScopeLauncher = FakeAppScopeLauncher(scope = appCoroutineScope),
                localizer = FakeLocalizer(),
                errorToStringMapper = errorToStringMapper,
                logger = logger,
                episodeMarkEvents = episodeMarkEvents,
            ),
        )
    }

    private fun createTestNextEpisode(
        showId: Long,
        showName: String,
        lastWatchedAt: Long? = null,
        firstAired: Long? = null,
        episodeId: Long = showId * 100,
        isStarted: Boolean = true,
        seasonNumber: Long = 1L,
        episodeNumber: Long = 1L,
        episodeName: String? = "Episode 1",
        remainingCount: Long = 0,
        remainingRuntime: Long = 0,
    ): NextEpisodeWithShow = NextEpisodeWithShow(
        showId = showId,
        episodeId = episodeId,
        episodeName = episodeName,
        seasonId = showId * 10,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        runtime = 45L,
        stillPath = null,
        overview = "Test overview",
        showName = showName,
        showPoster = null,
        showStatus = "Returning Series",
        showYear = "2024",
        firstAired = firstAired,
        lastWatchedAt = lastWatchedAt,
        seasonCount = 3L,
        episodeCount = 10L,
        watchedCount = 5L,
        totalCount = 30L,
        remainingCount = remainingCount,
        remainingRuntime = remainingRuntime,
        isStarted = isStarted,
    )
}
