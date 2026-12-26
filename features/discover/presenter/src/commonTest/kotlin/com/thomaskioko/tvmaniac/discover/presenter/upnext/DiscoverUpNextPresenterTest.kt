package com.thomaskioko.tvmaniac.discover.presenter.upnext

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.ScreenSource
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.progress.nav.UpNextRoute
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import com.thomaskioko.tvmaniac.upnext.testing.FakeUpNextRepository
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class DiscoverUpNextPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val upNextRepository = FakeUpNextRepository()
    private val observeUpNextInteractor = ObserveUpNextInteractor(upNextRepository)

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map next episodes into state`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            upNextRepository.setNextEpisodesForWatchlist(nextEpisodes())

            var state = awaitItem()
            while (state.nextEpisodes.isEmpty()) {
                state = awaitItem()
            }
            state.nextEpisodes.size shouldBe 1
            state.nextEpisodes.first().showId shouldBe 1L
            state.nextEpisodes.first().episodeNumberFormatted shouldBe "S1E1"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open episode sheet when episode is long pressed`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(DiscoverEpisodeLongPressed(showId = 1L, episodeId = 99L))

            awaitNavigateTo(
                EpisodeSheetRoute(EpisodeSheetParam(episodeId = 99L, source = ScreenSource.DISCOVER)),
            )
        }
    }

    @Test
    fun `should open the up next screen given more is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(UpNextMoreClicked)

            awaitNavigateTo(UpNextRoute)
        }
    }

    @Test
    fun `should give each row its menu items given an up next episode`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(nextEpisodes())
        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().nextEpisodes.single().menuItems.map { it.item }.shouldContainExactly(
                EpisodeMenuItem.MarkWatched,
                EpisodeMenuItem.MarkUpToHere,
                EpisodeMenuItem.MarkSeason,
                EpisodeMenuItem.OpenShow,
                EpisodeMenuItem.OpenSeason,
                EpisodeMenuItem.Rate,
                EpisodeMenuItem.StopTracking,
            )
        }
    }

    @Test
    fun `should ask to confirm the episode of the row given mark season watched is chosen`() = runTest {
        upNextRepository.setNextEpisodesForWatchlist(nextEpisodes())
        val navigator = FakeNavigator()
        val presenter = buildPresenter(navigator = navigator)

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            presenter.dispatch(DiscoverUpNextAction.EpisodeMenuItemClicked(episodeId = 99L, item = EpisodeMenuItem.MarkSeason))

            navigator.activatedOverlays.shouldContainExactly(
                MarkConfirmationRoute(
                    MarkConfirmationParam(
                        kind = MarkConfirmationKind.SEASON,
                        showId = 1L,
                        episodeId = 99L,
                        seasonNumber = 1L,
                        episodeNumber = 1L,
                    ),
                ),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun buildPresenter(
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        navigator: Navigator = NoOpNavigator(),
    ): DiscoverUpNextPresenter = DiscoverUpNextPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        navigator = navigator,
        observeUpNextInteractor = observeUpNextInteractor,
        episodeTrackingFactory = testEpisodeTrackingFactory(
            navigator = navigator,
            episodeRepository = FakeEpisodeRepository(),
            datastoreRepository = FakeDatastoreRepository(),
            ratingsRepository = FakeRatingsRepository(),
            subscriptionManager = FakeSubscriptionManager(),
            followedShowsRepository = FakeFollowedShowsRepository(),
            libraryRepository = FakeLibraryRepository(),
            appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
            localizer = FakeLocalizer(),
            errorToStringMapper = { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
        ),
    ).also { lifecycle.resume() }

    private fun nextEpisodes() = listOf(
        NextEpisodeWithShow(
            showId = 1L,
            showName = "Test Show",
            showPoster = "/poster.jpg",
            showStatus = "Ended",
            showYear = "2024",
            episodeId = 99L,
            episodeName = "Pilot",
            seasonId = 2L,
            seasonNumber = 1L,
            episodeNumber = 1L,
            runtime = 45L,
            stillPath = "/still.jpg",
            overview = "Overview",
            seasonCount = 2,
            episodeCount = 12,
            watchedCount = 0,
            totalCount = 10,
        ),
    )
}
