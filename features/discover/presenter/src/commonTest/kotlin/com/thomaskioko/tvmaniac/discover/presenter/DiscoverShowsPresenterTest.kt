package com.thomaskioko.tvmaniac.discover.presenter

import app.cash.turbine.Event
import app.cash.turbine.test
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.coroutines.FakeAppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.featuredshows.api.FeaturedShowsRepository
import com.thomaskioko.tvmaniac.data.featuredshows.api.interactor.FeaturedShowsInteractor
import com.thomaskioko.tvmaniac.data.featuredshows.testing.FakeFeaturedShowsRepository
import com.thomaskioko.tvmaniac.data.library.testing.FakeLibraryRepository
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsInteractor
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.topratedshows.testing.FakeTopRatedShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsInteractor
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsInteractor
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsRepository
import com.thomaskioko.tvmaniac.discover.presenter.catalog.DiscoverCatalogPresenter
import com.thomaskioko.tvmaniac.discover.presenter.catalog.di.DiscoverCatalogChildGraph
import com.thomaskioko.tvmaniac.discover.presenter.featured.DiscoverFeaturedPresenter
import com.thomaskioko.tvmaniac.discover.presenter.featured.di.DiscoverFeaturedChildGraph
import com.thomaskioko.tvmaniac.discover.presenter.startwatching.DiscoverStartWatchingPresenter
import com.thomaskioko.tvmaniac.discover.presenter.startwatching.di.DiscoverStartWatchingChildGraph
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextAction
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextPresenter
import com.thomaskioko.tvmaniac.discover.presenter.upnext.di.DiscoverUpNextChildGraph
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveFeaturedShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObservePopularShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTopRatedShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTrendingShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveUpcomingShowsInteractor
import com.thomaskioko.tvmaniac.domain.genre.GenreShowsInteractor
import com.thomaskioko.tvmaniac.domain.startwatching.ObserveStartWatchingInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.testing.testEpisodeTrackingFactory
import com.thomaskioko.tvmaniac.followedshows.api.FollowedShowsRepository
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.search.nav.SearchRoute
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import com.thomaskioko.tvmaniac.startwatching.testing.FakeStartWatchingRepository
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsInteractor
import com.thomaskioko.tvmaniac.upnext.api.model.NextEpisodeWithShow
import com.thomaskioko.tvmaniac.upnext.testing.FakeUpNextRepository
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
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

class DiscoverShowsPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val featuredShowsRepository = FakeFeaturedShowsRepository()
    private val trendingShowsRepository = FakeTrendingShowsRepository()
    private val upcomingShowsRepository = FakeUpcomingShowsRepository()
    private val popularShowsRepository = FakePopularShowsRepository()
    private val topRatedShowsRepository = FakeTopRatedShowsRepository()
    private val genreRepository = FakeGenreRepository()
    private val startWatchingRepository = FakeStartWatchingRepository()
    private val upNextRepository = FakeUpNextRepository()
    private val accountManager = FakeAccountManager()
    private val datastoreRepository = FakeDatastoreRepository()
    private val fakeLocalizer = FakeLocalizer()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should derive loaded screen state from featured and catalog children`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            setCatalogData(showList())

            var state = awaitItem()
            while (state.isLoading) {
                state = awaitItem()
            }
            state.isLoading shouldBe false
            state.isEmpty shouldBe false
            state.isRefreshing shouldBe false
            state.showError shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show content given only the local shows have data`() = runTest {
        startWatchingRepository.setStartWatchingShows(
            listOf(
                StartWatchingShow(
                    showId = 1L,
                    tmdbId = 11L,
                    title = "Breaking Bad",
                    posterPath = "/1.jpg",
                    year = "2008",
                    inLibrary = true,
                ),
            ),
        )
        val presenter = buildPresenter()

        presenter.state.test {
            setCatalogData(persistentListOf())

            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.isEmpty shouldBe false
            state.isLoading shouldBe false
            state.showError shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should navigate to search when search icon is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(SearchIconClicked)

            awaitNavigateTo(SearchRoute)
        }
    }

    @Test
    fun `should fan out refresh to children and converge to loaded state`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            presenter.dispatch(RefreshData)
            setCatalogData(showList())

            var state = awaitItem()
            while (state.isLoading || state.isEmpty) {
                state = awaitItem()
            }
            state.isEmpty shouldBe false
            state.isLoading shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not show the empty view given each section has stored shows`() = runTest {
        setCatalogData(showList())
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val states = cancelAndConsumeRemainingEvents()
                .filterIsInstance<Event.Item<DiscoverViewState>>()
                .map { it.value }
            states.filter { it.isEmpty } shouldBe emptyList()
        }
    }

    @Test
    fun `should show the loader given the stored shows are not read yet`() = runTest {
        setCatalogData(showList())
        val presenter = buildPresenter()

        presenter.state.test {
            // Initial state, before the section presenters report
            skipItems(1)

            val state = awaitItem()
            state.isLoading shouldBe true
            state.isEmpty shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should end on the empty view given the first load finished with nothing to show`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.isRefreshing shouldBe false
            state.isLoading shouldBe false
            state.isEmpty shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should keep the load error on the screen given there are no shows`() = runTest {
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val states = cancelAndConsumeRemainingEvents()
                .filterIsInstance<Event.Item<DiscoverViewState>>()
                .map { it.value }
            states.mapNotNull { it.message } shouldBe emptyList()
            states.last().loadError shouldBe "Couldn't load shows."
            states.last().isEmpty shouldBe false
        }
    }

    @Test
    fun `should remove the load error given a retry finds shows`() = runTest {
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()
            expectMostRecentItem().showError shouldBe true

            featuredShowsRepository.setFetchError(null)
            setCatalogData(showList())
            presenter.dispatch(RefreshData)
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showError shouldBe false
            state.isEmpty shouldBe false
            state.message shouldBe null
        }
    }

    @Test
    fun `should send the error as a message given there are shows`() = runTest {
        setCatalogData(showList())
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showError shouldBe false
            state.message?.message shouldBe "Couldn't load shows."
        }
    }

    @Test
    fun `should show no message given featured and catalog fail with the same text and the message is shown`() = runTest {
        setCatalogData(showList())
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        trendingShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()
            val message = expectMostRecentItem().message
            message?.message shouldBe "Couldn't load shows."

            presenter.dispatch(MessageShown(message!!.id))
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().message shouldBe null
        }
    }

    @Test
    fun `should show no load error given an equal pair is closed after the shows are gone`() = runTest {
        setCatalogData(showList())
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        trendingShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()
            val message = expectMostRecentItem().message
            message?.message shouldBe "Couldn't load shows."

            setCatalogData(emptyList())
            testScheduler.advanceUntilIdle()
            expectMostRecentItem().loadError shouldBe "Couldn't load shows."

            presenter.dispatch(MessageShown(message!!.id))
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.loadError shouldBe null
            state.message shouldBe null
        }
    }

    @Test
    fun `should show the error and retry given the only stored shows are in hidden sections and the load fails`() = runTest {
        trendingShowsRepository.setTrendingShows(showList())
        datastoreRepository.saveHiddenDiscoverSections(setOf(DiscoverSection.TRENDING_TODAY))
        featuredShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.showError shouldBe true
            state.loadError shouldBe "Couldn't load shows."
            state.isEmpty shouldBe false
            state.message shouldBe null
        }
    }

    @Test
    fun `should show nothing to show given the only stored shows are in hidden sections`() = runTest {
        trendingShowsRepository.setTrendingShows(showList())
        datastoreRepository.saveHiddenDiscoverSections(setOf(DiscoverSection.TRENDING_TODAY))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.isEmpty shouldBe true
            state.showError shouldBe false
            state.isLoading shouldBe false
        }
    }

    @Test
    fun `should show nothing to show given the only start watching shows are in a hidden section`() = runTest {
        startWatchingRepository.setStartWatchingShows(
            listOf(
                StartWatchingShow(
                    showId = 1L,
                    tmdbId = 11L,
                    title = "Breaking Bad",
                    posterPath = "/1.jpg",
                    year = "2008",
                    inLibrary = true,
                ),
            ),
        )
        datastoreRepository.saveHiddenDiscoverSections(setOf(DiscoverSection.START_WATCHING))
        val presenter = buildPresenter()

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().isEmpty shouldBe true
        }
    }

    @Test
    fun `should show no message given an earlier load fails after a later load succeeded`() = runTest {
        setCatalogData(showList())
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            featuredFetcher = featuredShowsRepository.failingFirstFetchAfter(gate, IllegalStateException("Earlier error.")),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            presenter.dispatch(RefreshData)
            testScheduler.runCurrent()
            gate.complete(Unit)
            testScheduler.runCurrent()

            expectMostRecentItem().message shouldBe null
        }
    }

    @Test
    fun `should show no load error given an earlier load fails after a later load succeeded`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            featuredFetcher = featuredShowsRepository.failingFirstFetchAfter(gate, IllegalStateException("Earlier error.")),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            presenter.dispatch(RefreshData)
            testScheduler.runCurrent()
            gate.complete(Unit)
            testScheduler.runCurrent()

            expectMostRecentItem().loadError shouldBe null
        }
    }

    @Test
    fun `should show the error of the later load given an earlier load fails after it`() = runTest {
        setCatalogData(showList())
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            featuredFetcher = featuredShowsRepository.failingFirstFetchAfter(
                gate = gate,
                error = IllegalStateException("Earlier error."),
                laterError = IllegalStateException("Later error."),
            ),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            presenter.dispatch(RefreshData)
            testScheduler.runCurrent()
            gate.complete(Unit)
            testScheduler.runCurrent()

            expectMostRecentItem().message?.message shouldBe "Later error."
        }
    }

    @Test
    fun `should keep the message of the catalog given the featured load fails after it`() = runTest {
        setCatalogData(showList())
        trendingShowsRepository.setFetchError(IllegalStateException("Catalog error."))
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            featuredFetcher = featuredShowsRepository.failingFirstFetchAfter(gate, IllegalStateException("Featured error.")),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            val first = expectMostRecentItem().message
            first?.message shouldBe "Catalog error."

            gate.complete(Unit)
            testScheduler.runCurrent()
            presenter.state.value.message shouldBe first

            presenter.dispatch(MessageShown(first!!.id))
            testScheduler.runCurrent()
            presenter.state.value.message?.message shouldBe "Featured error."
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show a message with another text given an equal pair was closed`() = runTest {
        setCatalogData(showList())
        trendingShowsRepository.setFetchError(IllegalStateException("Couldn't load shows."))
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            featuredFetcher = featuredShowsRepository.failingFirstFetchAfter(gate, IllegalStateException("Other error.")),
            popularFetcher = popularShowsRepository.failingWith(IllegalStateException("Couldn't load shows.")),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            val pair = expectMostRecentItem().message
            pair?.message shouldBe "Couldn't load shows."

            presenter.dispatch(MessageShown(pair!!.id))
            testScheduler.runCurrent()
            presenter.state.value.message shouldBe null

            gate.complete(Unit)
            testScheduler.runCurrent()
            presenter.state.value.message?.message shouldBe "Other error."
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show no message given an earlier catalog load fails after a later load succeeded`() = runTest {
        setCatalogData(showList())
        val gate = CompletableDeferred<Unit>()
        val presenter = buildPresenter(
            trendingFetcher = trendingShowsRepository.failingFirstFetchAfter(gate, IllegalStateException("Earlier error.")),
        )

        presenter.state.test {
            testScheduler.runCurrent()
            presenter.dispatch(RefreshData)
            testScheduler.runCurrent()
            gate.complete(Unit)
            testScheduler.runCurrent()

            presenter.state.value.message shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun TrendingShowsRepository.failingFirstFetchAfter(
        gate: CompletableDeferred<Unit>,
        error: Throwable,
    ): TrendingShowsRepository {
        var calls = 0
        return object : TrendingShowsRepository by this {
            override suspend fun fetchTrendingShows(forceRefresh: Boolean, page: Long) {
                if (calls++ == 0) {
                    gate.await()
                    throw error
                }
            }
        }
    }

    private fun PopularShowsRepository.failingWith(error: Throwable): PopularShowsRepository =
        object : PopularShowsRepository by this {
            override suspend fun fetchPopularShows(forceRefresh: Boolean, page: Long) {
                throw error
            }
        }

    private fun FeaturedShowsRepository.failingFirstFetchAfter(
        gate: CompletableDeferred<Unit>,
        error: Throwable,
        laterError: Throwable? = null,
    ): FeaturedShowsRepository {
        var calls = 0
        return object : FeaturedShowsRepository by this {
            override suspend fun fetchFeaturedShows(forceRefresh: Boolean, page: Long) {
                if (calls++ == 0) {
                    gate.await()
                    throw error
                }
                laterError?.let { throw it }
            }
        }
    }

    private suspend fun setCatalogData(list: List<ShowEntity>) {
        genreRepository.setGenreResult(emptyList())
        featuredShowsRepository.setFeaturedShows(list)
        trendingShowsRepository.setTrendingShows(list)
        upcomingShowsRepository.setUpcomingShows(list)
        popularShowsRepository.setPopularShows(list)
        topRatedShowsRepository.setTopRatedShows(list)
    }

    @Test
    fun `should show the error until closed given stop tracking an up next episode fails`() = runTest {
        setCatalogData(showList())
        upNextRepository.setNextEpisodesForWatchlist(listOf(upNextEpisode()))
        val presenter = buildPresenter(
            followedShowsRepository = object : FollowedShowsRepository by FakeFollowedShowsRepository() {
                override suspend fun removeFollowedShow(showId: Long): Unit = throw IllegalStateException("Couldn't stop tracking.")
            },
        )

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            presenter.upNextPresenter.dispatch(
                DiscoverUpNextAction.EpisodeMenuItemClicked(episodeId = 99L, item = EpisodeMenuItem.StopTracking),
            )
            testScheduler.advanceUntilIdle()

            val message = expectMostRecentItem().message
            message?.message shouldBe "Couldn't stop tracking."

            presenter.dispatch(MessageShown(message!!.id))
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().message shouldBe null
        }
    }

    @Test
    fun `should keep a menu error as a message until closed given every section is empty`() = runTest {
        setCatalogData(persistentListOf())
        upNextRepository.setNextEpisodesForWatchlist(listOf(upNextEpisode()))
        val presenter = buildPresenter(
            followedShowsRepository = object : FollowedShowsRepository by FakeFollowedShowsRepository() {
                override suspend fun removeFollowedShow(showId: Long) {
                    upNextRepository.setNextEpisodesForWatchlist(emptyList())
                    throw IllegalStateException("Couldn't stop tracking.")
                }
            },
        )

        presenter.state.test {
            testScheduler.advanceUntilIdle()

            presenter.upNextPresenter.dispatch(
                DiscoverUpNextAction.EpisodeMenuItemClicked(episodeId = 99L, item = EpisodeMenuItem.StopTracking),
            )
            testScheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.loadError shouldBe null
            state.message?.message shouldBe "Couldn't stop tracking."

            presenter.dispatch(MessageShown(state.message!!.id))
            testScheduler.advanceUntilIdle()

            expectMostRecentItem().message shouldBe null
        }
    }

    private fun upNextEpisode() = NextEpisodeWithShow(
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
    )

    private fun showList() = List(3) {
        ShowEntity(showId = 84958L, tmdbId = 84958L, title = "Loki", posterPath = "/loki.jpg", inLibrary = false)
    }.toImmutableList()

    private fun buildPresenter(
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        navigator: Navigator = NoOpNavigator(),
        featuredFetcher: FeaturedShowsRepository = featuredShowsRepository,
        trendingFetcher: TrendingShowsRepository = trendingShowsRepository,
        popularFetcher: PopularShowsRepository = popularShowsRepository,
        followedShowsRepository: FollowedShowsRepository = FakeFollowedShowsRepository(),
    ): DiscoverShowsPresenter = DiscoverShowsPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        featuredGraphFactory = featuredFactory(navigator, featuredFetcher),
        catalogGraphFactory = catalogFactory(navigator, trendingFetcher, popularFetcher),
        upNextGraphFactory = upNextFactory(navigator, followedShowsRepository),
        startWatchingGraphFactory = startWatchingFactory(navigator),
        navigator = navigator,
    ).also { lifecycle.resume() }

    private fun featuredFactory(
        navigator: Navigator,
        featuredFetcher: FeaturedShowsRepository,
    ) = object : DiscoverFeaturedChildGraph.Factory {
        override fun createDiscoverFeaturedGraph(componentContext: ComponentContext): DiscoverFeaturedChildGraph =
            object : DiscoverFeaturedChildGraph {
                override val discoverFeaturedPresenter = DiscoverFeaturedPresenter(
                    componentContext = componentContext,
                    navigator = navigator,
                    observeFeaturedShowsInteractor = ObserveFeaturedShowsInteractor(featuredShowsRepository),
                    featuredShowsInteractor = FeaturedShowsInteractor(featuredFetcher, dispatchers),
                    accountManager = accountManager,
                    errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
                    logger = FakeLogger(),
                )
            }
    }

    private fun catalogFactory(
        navigator: Navigator,
        trendingFetcher: TrendingShowsRepository,
        popularFetcher: PopularShowsRepository,
    ) = object : DiscoverCatalogChildGraph.Factory {
        override fun createDiscoverCatalogGraph(componentContext: ComponentContext): DiscoverCatalogChildGraph =
            object : DiscoverCatalogChildGraph {
                override val discoverCatalogPresenter = DiscoverCatalogPresenter(
                    componentContext = componentContext,
                    navigator = navigator,
                    observeTrendingShowsInteractor = ObserveTrendingShowsInteractor(trendingShowsRepository),
                    observeUpcomingShowsInteractor = ObserveUpcomingShowsInteractor(upcomingShowsRepository),
                    observePopularShowsInteractor = ObservePopularShowsInteractor(popularShowsRepository),
                    observeTopRatedShowsInteractor = ObserveTopRatedShowsInteractor(topRatedShowsRepository),
                    trendingShowsInteractor = TrendingShowsInteractor(trendingFetcher, dispatchers),
                    upcomingShowsInteractor = UpcomingShowsInteractor(upcomingShowsRepository, dispatchers),
                    popularShowsInteractor = PopularShowsInteractor(popularFetcher, dispatchers),
                    topRatedShowsInteractor = TopRatedShowsInteractor(topRatedShowsRepository, dispatchers),
                    genreShowsInteractor = GenreShowsInteractor(genreRepository, dispatchers),
                    accountManager = accountManager,
                    datastoreRepository = datastoreRepository,
                    localizer = fakeLocalizer,
                    errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
                    logger = FakeLogger(),
                )
            }
    }

    private fun upNextFactory(
        navigator: Navigator,
        followedShowsRepository: FollowedShowsRepository,
    ) = object : DiscoverUpNextChildGraph.Factory {
        override fun createDiscoverUpNextGraph(componentContext: ComponentContext): DiscoverUpNextChildGraph =
            object : DiscoverUpNextChildGraph {
                override val discoverUpNextPresenter = DiscoverUpNextPresenter(
                    componentContext = componentContext,
                    navigator = navigator,
                    observeUpNextInteractor = ObserveUpNextInteractor(upNextRepository),
                    episodeTrackingFactory = testEpisodeTrackingFactory(
                        navigator = navigator,
                        episodeRepository = FakeEpisodeRepository(),
                        datastoreRepository = datastoreRepository,
                        ratingsRepository = FakeRatingsRepository(),
                        subscriptionManager = FakeSubscriptionManager(),
                        followedShowsRepository = followedShowsRepository,
                        libraryRepository = FakeLibraryRepository(),
                        appScopeLauncher = FakeAppScopeLauncher(scope = CoroutineScope(testDispatcher)),
                        localizer = fakeLocalizer,
                        errorToStringMapper = { throwable, _ -> throwable.message ?: "Test error" },
                        logger = FakeLogger(),
                    ),
                )
            }
    }

    private fun startWatchingFactory(navigator: Navigator) = object : DiscoverStartWatchingChildGraph.Factory {
        override fun createDiscoverStartWatchingGraph(componentContext: ComponentContext): DiscoverStartWatchingChildGraph =
            object : DiscoverStartWatchingChildGraph {
                override val discoverStartWatchingPresenter = DiscoverStartWatchingPresenter(
                    componentContext = componentContext,
                    navigator = navigator,
                    observeStartWatchingInteractor = ObserveStartWatchingInteractor(startWatchingRepository),
                    datastoreRepository = datastoreRepository,
                    localizer = fakeLocalizer,
                )
            }
    }
}
