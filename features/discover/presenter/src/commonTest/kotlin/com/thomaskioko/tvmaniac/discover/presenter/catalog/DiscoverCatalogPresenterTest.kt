package com.thomaskioko.tvmaniac.discover.presenter.catalog

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsInteractor
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.topratedshows.testing.FakeTopRatedShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsInteractor
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObservePopularShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTopRatedShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTrendingShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveUpcomingShowsInteractor
import com.thomaskioko.tvmaniac.domain.genre.GenreShowsInteractor
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.sectionbrowse.nav.SectionBrowseRoute
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.Category
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsInteractor
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class DiscoverCatalogPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val trendingShowsRepository = FakeTrendingShowsRepository()
    private val upcomingShowsRepository = FakeUpcomingShowsRepository()
    private val popularShowsRepository = FakePopularShowsRepository()
    private val topRatedShowsRepository = FakeTopRatedShowsRepository()
    private val genreRepository = FakeGenreRepository()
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
    fun `should stop refreshing given the load finished with nothing to show`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            var state = awaitItem()
            while (state.isRefreshing) {
                state = awaitItem()
            }

            state.isRefreshing shouldBe false
            state.isInitial shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should keep refreshing given the stored shows are not read yet`() = runTest {
        trendingShowsRepository.setTrendingShows(showList())
        val presenter = buildPresenter()

        presenter.state.test {
            val initial = awaitItem()
            initial.isInitial shouldBe true
            initial.isRefreshing shouldBe true

            val loaded = awaitItem()
            loaded.isInitial shouldBe false
            loaded.trendingShows shouldBe expectedShows()
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit rail shows and titles when repositories have data`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            genreRepository.setGenreResult(emptyList())
            trendingShowsRepository.setTrendingShows(showList())
            upcomingShowsRepository.setUpcomingShows(showList())
            popularShowsRepository.setPopularShows(showList())
            topRatedShowsRepository.setTopRatedShows(showList())

            var state = awaitItem()
            while (state.trendingShows.isEmpty() || state.topRatedShows.isEmpty()) {
                state = awaitItem()
            }

            state.trendingShows shouldBe expectedShows()
            state.upcomingShows shouldBe expectedShows()
            state.popularShows shouldBe expectedShows()
            state.topRatedShows shouldBe expectedShows()
            state.trendingTitle shouldBe fakeLocalizer.getString(StringResourceKey.LabelDiscoverTrendingToday)
            state.upcomingTitle shouldBe fakeLocalizer.getString(StringResourceKey.LabelDiscoverUpcoming)
            state.popularTitle shouldBe fakeLocalizer.getString(StringResourceKey.LabelDiscoverPopular)
            state.topRatedTitle shouldBe fakeLocalizer.getString(StringResourceKey.LabelDiscoverTopRated)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should report section not visible given it is hidden while keeping its data`() = runTest {
        datastoreRepository.saveHiddenDiscoverSections(setOf(DiscoverSection.POPULAR))
        val presenter = buildPresenter()

        presenter.state.test {
            genreRepository.setGenreResult(emptyList())
            trendingShowsRepository.setTrendingShows(showList())
            upcomingShowsRepository.setUpcomingShows(showList())
            popularShowsRepository.setPopularShows(showList())
            topRatedShowsRepository.setTopRatedShows(showList())

            var state = awaitItem()
            while (state.popularShows.isEmpty()) {
                state = awaitItem()
            }

            state.popularShows shouldBe expectedShows()
            state.popularVisible shouldBe false
            state.trendingVisible shouldBe true
            state.upcomingVisible shouldBe true
            state.topRatedVisible shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should navigate to show details when catalog show is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(CatalogShowClicked(showId = 84958L))

            awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = 84958L)))
        }
    }

    @Test
    fun `should open the section page and the full list of Upcoming given See All is tapped`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(TrendingMoreClicked)
            awaitNavigateTo(SectionBrowseRoute(BrowseSection.TRENDING))

            presenter.dispatch(UpcomingMoreClicked)
            awaitNavigateTo(MoreShowsRoute(Category.UPCOMING.id))

            presenter.dispatch(PopularMoreClicked)
            awaitNavigateTo(SectionBrowseRoute(BrowseSection.POPULAR))

            presenter.dispatch(TopRatedMoreClicked)
            awaitNavigateTo(SectionBrowseRoute(BrowseSection.TOP_RATED))
        }
    }

    @Test
    fun `should round the score to one decimal and leave out a score of zero given stored shows`() = runTest {
        val shows = showList().take(2)
        trendingShowsRepository.setTrendingShows(
            listOf(shows[0].copy(voteAverage = 7.46), shows[1].copy(voteAverage = 0.0)).toImmutableList(),
        )
        val presenter = buildPresenter()

        presenter.state.test {
            var state = awaitItem()
            while (state.trendingShows.isEmpty()) {
                state = awaitItem()
            }

            state.trendingShows.map { it.score } shouldBe listOf(7.5, null)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show the start date of an upcoming show and the score of a trending show given both have a date and a score`() = runTest {
        val shows = listOf(showList().first().copy(voteAverage = 7.46, firstAirDate = "2027-01-15"))
        trendingShowsRepository.setTrendingShows(shows)
        upcomingShowsRepository.setUpcomingShows(shows)
        val presenter = buildPresenter()

        presenter.state.test {
            var state = awaitItem()
            while (state.trendingShows.isEmpty() || state.upcomingShows.isEmpty()) {
                state = awaitItem()
            }

            state.trendingShows.map { it.score to it.date } shouldBe listOf(7.5 to null)
            state.upcomingShows.map { it.score to it.date } shouldBe listOf(null to "2027-01-15T00:00:00Z MMMd en")
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should show no start date given a date that does not exist`() = runTest {
        upcomingShowsRepository.setUpcomingShows(listOf(showList().first().copy(firstAirDate = "2027-02-30")))
        val presenter = buildPresenter()

        presenter.state.test {
            var state = awaitItem()
            while (state.upcomingShows.isEmpty()) {
                state = awaitItem()
            }

            state.upcomingShows.map { it.date } shouldBe listOf(null)
            cancelAndConsumeRemainingEvents()
        }
    }

    private fun buildPresenter(
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        navigator: Navigator = NoOpNavigator(),
    ): DiscoverCatalogPresenter = DiscoverCatalogPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        navigator = navigator,
        observeTrendingShowsInteractor = ObserveTrendingShowsInteractor(trendingShowsRepository),
        observeUpcomingShowsInteractor = ObserveUpcomingShowsInteractor(upcomingShowsRepository),
        observePopularShowsInteractor = ObservePopularShowsInteractor(popularShowsRepository),
        observeTopRatedShowsInteractor = ObserveTopRatedShowsInteractor(topRatedShowsRepository),
        trendingShowsInteractor = TrendingShowsInteractor(trendingShowsRepository, dispatchers),
        upcomingShowsInteractor = UpcomingShowsInteractor(upcomingShowsRepository, dispatchers),
        popularShowsInteractor = PopularShowsInteractor(popularShowsRepository, dispatchers),
        topRatedShowsInteractor = TopRatedShowsInteractor(topRatedShowsRepository, dispatchers),
        genreShowsInteractor = GenreShowsInteractor(genreRepository, dispatchers),
        accountManager = accountManager,
        datastoreRepository = datastoreRepository,
        localizer = fakeLocalizer,
        formatterUtil = FakeFormatterUtil(),
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
        logger = FakeLogger(),
    ).also { lifecycle.resume() }

    private fun showList() = List(3) {
        ShowEntity(showId = 84958L, tmdbId = 84958L, title = "Loki", posterPath = "/loki.jpg", inLibrary = false)
    }.toImmutableList()

    private fun expectedShows() = showList().map {
        com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow(
            showId = it.showId,
            tmdbId = it.tmdbId,
            title = it.title,
            posterImageUrl = it.posterPath,
            inLibrary = it.inLibrary,
            overView = it.overview,
        )
    }.toImmutableList()
}
