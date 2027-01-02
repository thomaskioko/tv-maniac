package com.thomaskioko.tvmaniac.sectionbrowse.presenter

import app.cash.turbine.Event
import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.topratedshows.testing.FakeTopRatedShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.domain.discover.FetchSectionRowInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveSectionRowsInteractor
import com.thomaskioko.tvmaniac.domain.genre.FetchGenresInteractor
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genre.model.TraktGenreEntity
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.moreshows.nav.UpcomingMonthRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionBrowseLabels
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionIcon
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.Category
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class SectionBrowsePresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val genreRepository = FakeGenreRepository()
    private val trendingRepository = FakeTrendingShowsRepository()
    private val popularRepository = FakePopularShowsRepository()
    private val topRatedRepository = FakeTopRatedShowsRepository()
    private val upcomingRepository = FakeUpcomingShowsRepository()
    private val dateTimeProvider = FakeDateTimeProvider()

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        genreRepository.setGenres(GENRES)
        trendingRepository.setTrendingShows(listOf(show(id = 1L)))
        GENRES.forEach { genreRepository.setGenreShowsOnFetch(it.slug, GenreShowCategory.TRENDING, listOf(show(id = 2L))) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should load only the first two rows given the page opens`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()

            state.title shouldBe "Trending Today"
            state.subtitle shouldBe "By genre"
            state.labels shouldBe SectionBrowseLabels(seeAll = "See All", retry = "Retry", back = "Back")
            state.headerImageUrl shouldBe "/backdrop-1.jpg"
            state.isLoadingRows shouldBe false
            state.rows.map { it.title } shouldBe listOf("All", "Action", "Comedy", "Drama", "Fantasy")
            state.rows.map { it.isLoading } shouldBe listOf(false, false, true, true, true)
            trendingRepository.fetches() shouldBe listOf(false)
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action")
        }
    }

    @Test
    fun `should load the first genre in alphabetical order given no names are stored`() = runTest(testDispatcher) {
        genreRepository.setGenres(emptyList())
        genreRepository.setGenresOnFetch(GENRES.reversed())
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.size shouldBe 5
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action")
        }
    }

    @Test
    fun `should use the title and the list and the full lists of the section given another section opens`() = runTest(testDispatcher) {
        val cases = listOf(
            Triple(BrowseSection.POPULAR, "Popular", Category.POPULAR),
            Triple(BrowseSection.TOP_RATED, "Top Rated", Category.TOP_RATED),
        )
        cases.forEach { (section, title, category) ->
            val navigator = TestNavigator()
            val presenter = buildPresenter(navigator = navigator, section = section)

            presenter.state.value.title shouldBe title
            navigator.test {
                presenter.dispatch(RowSeeAllClicked("all"))
                awaitNavigateTo(MoreShowsRoute(category.id))
                presenter.dispatch(RowSeeAllClicked("genre:drama"))
                awaitNavigateTo(
                    GenreShowsRoute(GenreShowsParam(slug = "drama", name = "Drama", category = GenreShowsListType.valueOf(section.name))),
                )
            }
            advanceUntilIdle()
            popularRepository.fetches().size shouldBe 1
            topRatedRepository.fetches().size shouldBe if (section == BrowseSection.TOP_RATED) 1 else 0
        }
        trendingRepository.fetches() shouldBe emptyList()
    }

    @Test
    fun `should use the backdrop of the first show of the first shown row given All is empty`() = runTest(testDispatcher) {
        trendingRepository.setTrendingShows(emptyList())
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.rows.first().id shouldBe "genre:action"
            state.headerImageUrl shouldBe "/backdrop-2.jpg"
        }
    }

    @Test
    fun `should round the score and leave it out given a score of zero`() = runTest(testDispatcher) {
        trendingRepository.setTrendingShows(listOf(show(id = 1L, voteAverage = 7.46), show(id = 2L, voteAverage = 0.0)))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.first().shows.map { it.score } shouldBe listOf(7.5, null)
        }
    }

    @Test
    fun `should load the visible row and the next one given 250 milliseconds passed`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("genre:comedy")))
            advanceTimeBy(249)
            runCurrent()
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action")

            advanceTimeBy(1)
            runCurrent()
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action", "comedy", "drama")
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should load only the last visible rows given the page scrolls past the others`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("genre:comedy")))
            advanceTimeBy(100)
            presenter.dispatch(VisibleRowsChanged(listOf("genre:fantasy")))
            advanceUntilIdle()

            genreRepository.fetchedGenreSlugs() shouldBe listOf("action", "fantasy")
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should not load a row again given it is loaded`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("all")))
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("all")))
            advanceUntilIdle()

            trendingRepository.fetches() shouldBe listOf(false)
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action")
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should keep a row until its load ends and then remove it given it has no shows`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        genreRepository.setGenreShowsFetchGate("action", gate)
        genreRepository.setGenreShowsOnFetch("action", GenreShowCategory.TRENDING, emptyList())
        val presenter = buildPresenter()

        presenter.state.test {
            runCurrent()
            val loading = expectMostRecentItem().rows[1]
            loading.id shouldBe "genre:action"
            loading.isLoading shouldBe true

            gate.complete(Unit)
            advanceUntilIdle()
            expectMostRecentItem().rows.map { it.id } shouldBe listOf("all", "genre:comedy", "genre:drama", "genre:fantasy")
        }
    }

    @Test
    fun `should never show a loaded row as empty given its shows arrive`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val rowCounts = cancelAndConsumeRemainingEvents()
                .filterIsInstance<Event.Item<SectionBrowseState>>()
                .map { it.value.rows.size }
            rowCounts.filter { it != 0 }.toSet() shouldBe setOf(5)
        }
    }

    @Test
    fun `should remove a loaded row given its stored shows are deleted`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.size shouldBe 5

            genreRepository.setGenreShows("action", GenreShowCategory.TRENDING, emptyList())
            advanceUntilIdle()
            expectMostRecentItem().rows.map { it.id } shouldBe listOf("all", "genre:comedy", "genre:drama", "genre:fantasy")
        }
    }

    @Test
    fun `should keep the other empty rows given only one empty row loaded`() = runTest(testDispatcher) {
        genreRepository.setGenreShowsOnFetch("action", GenreShowCategory.TRENDING, emptyList())
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.map { it.id } shouldBe listOf("all", "genre:comedy", "genre:drama", "genre:fantasy")
        }
    }

    @Test
    fun `should show the error in the row and load it again given a retry with nothing stored`() = runTest(testDispatcher) {
        genreRepository.setGenreShowsFetchError("action", IllegalStateException("boom"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            failed.rows[1].error shouldBe "mapped:boom"
            failed.rows[1].isLoading shouldBe false
            failed.message shouldBe null

            genreRepository.setGenreShowsFetchError("action", null)
            presenter.dispatch(RowRetryClicked("genre:action"))
            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            loaded.rows[1].error shouldBe null
            loaded.rows[1].shows.map { it.showId } shouldBe listOf(2L)
        }
    }

    @Test
    fun `should keep the stored shows and show a message given a row with stored shows fails`() = runTest(testDispatcher) {
        genreRepository.setGenreShows("action", GenreShowCategory.TRENDING, listOf(show(id = 9L)))
        genreRepository.setGenreShowsFetchError("action", IllegalStateException("boom"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.rows[1].error shouldBe null
            state.rows[1].shows.map { it.showId } shouldBe listOf(9L)
            state.message?.message shouldBe "mapped:boom"

            presenter.dispatch(SectionMessageShown(state.message!!.id))
            advanceUntilIdle()
            expectMostRecentItem().message shouldBe null
        }
    }

    @Test
    fun `should load only the rows that loaded or failed from the network given a refresh`() = runTest(testDispatcher) {
        genreRepository.setGenreShowsFetchError("comedy", IllegalStateException("boom"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("genre:comedy")))
            advanceUntilIdle()
            expectMostRecentItem().rows[2].error shouldBe "mapped:boom"

            val gate = CompletableDeferred<Unit>()
            genreRepository.setGenreShowsFetchGate("action", gate)
            presenter.dispatch(RefreshSection)
            runCurrent()
            expectMostRecentItem().isRefreshing shouldBe true

            presenter.dispatch(RefreshSection)
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()

            expectMostRecentItem().isRefreshing shouldBe false
            genreRepository.refreshedGenreSlugs().count { it == "action" } shouldBe 1
            genreRepository.refreshedGenreSlugs().toSet() shouldBe setOf("action", "comedy", "drama")
            trendingRepository.fetches().contains(true) shouldBe true
        }
    }

    @Test
    fun `should end the refresh after the rows are loaded given a pull to refresh`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val gate = CompletableDeferred<Unit>()
            genreRepository.setGenreShowsFetchGate("action", gate)
            val refresh = launch { presenter.refresh() }
            runCurrent()
            refresh.isCompleted shouldBe false

            gate.complete(Unit)
            advanceUntilIdle()

            refresh.isCompleted shouldBe true
            expectMostRecentItem().isRefreshing shouldBe false
        }
    }

    @Test
    fun `should end both refreshes after the rows are loaded given a second pull`() = runTest(testDispatcher) {
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val gate = CompletableDeferred<Unit>()
            genreRepository.setGenreShowsFetchGate("action", gate)
            val first = launch { presenter.refresh() }
            runCurrent()
            val second = launch { presenter.refresh() }
            runCurrent()
            second.isCompleted shouldBe false

            gate.complete(Unit)
            advanceUntilIdle()

            first.isCompleted shouldBe true
            second.isCompleted shouldBe true
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should end the refresh after the genre names are loaded given they failed before`() = runTest(testDispatcher) {
        genreRepository.setGenres(emptyList())
        genreRepository.setGenresFetchError(IllegalStateException("offline"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val gate = CompletableDeferred<Unit>()
            genreRepository.setGenresFetchError(null)
            genreRepository.setGenresOnFetch(GENRES)
            genreRepository.setGenresFetchGate(gate)
            val first = launch { presenter.refresh() }
            runCurrent()
            val second = launch { presenter.refresh() }
            runCurrent()
            first.isCompleted shouldBe false
            second.isCompleted shouldBe false

            gate.complete(Unit)
            advanceUntilIdle()

            first.isCompleted shouldBe true
            second.isCompleted shouldBe true
            expectMostRecentItem().rows.any { it.id == "genre:action" } shouldBe true
        }
    }

    @Test
    fun `should not load a failed row again given it is visible`() = runTest(testDispatcher) {
        genreRepository.setGenreShowsFetchError("action", IllegalStateException("boom"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(VisibleRowsChanged(listOf("genre:action")))
            advanceUntilIdle()

            genreRepository.fetchedGenreSlugs() shouldBe listOf("action", "comedy")
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should show the error of All given its load fails with nothing stored`() = runTest(testDispatcher) {
        trendingRepository.setTrendingShows(emptyList())
        trendingRepository.setFetchError(IllegalStateException("boom"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.first().error shouldBe "mapped:boom"
        }
    }

    @Test
    fun `should show an error and load the genres again given a retry with no stored genres`() = runTest(testDispatcher) {
        genreRepository.setGenres(emptyList())
        genreRepository.setGenresFetchError(IllegalStateException("offline"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            failed.loadError shouldBe "mapped:offline"
            failed.isLoadingRows shouldBe false

            genreRepository.setGenresFetchError(null)
            genreRepository.setGenresOnFetch(GENRES)
            presenter.dispatch(RetrySection)
            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            loaded.loadError shouldBe null
            loaded.rows.size shouldBe 5
            genreRepository.fetchedGenreSlugs() shouldBe listOf("action")
        }
    }

    @Test
    fun `should load the failed rows and the genres again given a retry of the page`() = runTest(testDispatcher) {
        trendingRepository.setTrendingShows(emptyList())
        trendingRepository.setFetchError(IllegalStateException("offline"))
        genreRepository.setGenres(emptyList())
        genreRepository.setGenresFetchError(IllegalStateException("offline"))
        val presenter = buildPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.single().error shouldBe "mapped:offline"

            trendingRepository.setFetchError(null)
            genreRepository.setGenresFetchError(null)
            genreRepository.setGenresOnFetch(GENRES)
            presenter.dispatch(RetrySection)
            advanceUntilIdle()

            expectMostRecentItem().loadError shouldBe null
            trendingRepository.fetches() shouldBe listOf(false, false)
        }
    }

    @Test
    fun `should open each destination given a tap`() = runTest(testDispatcher) {
        val navigator = TestNavigator()
        val presenter = buildPresenter(navigator)

        navigator.test {
            presenter.dispatch(SectionShowClicked(42L))
            awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = 42L)))

            presenter.dispatch(RowSeeAllClicked("all"))
            awaitNavigateTo(MoreShowsRoute(Category.TRENDING_TODAY.id))

            presenter.dispatch(RowSeeAllClicked("genre:drama"))
            awaitNavigateTo(GenreShowsRoute(GenreShowsParam(slug = "drama", name = "Drama", category = GenreShowsListType.TRENDING)))

            presenter.dispatch(SectionBackClicked)
            awaitNavigateBack()
        }
    }

    @Test
    fun `should show the months with a year only for the next year and dates in place of scores given Coming Soon opens in December`() =
        runTest(testDispatcher) {
            val presenter = buildComingSoonPresenter()

            presenter.state.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.title shouldBe "Coming Soon"
                state.subtitle shouldBe "By month"
                state.icon shouldBe SectionIcon.MONTH
                state.isLoadingRows shouldBe false
                state.headerImageUrl shouldBe "/backdrop-1.jpg"
                state.rows.map { it.id } shouldBe MONTHS.map { "month:$it" }
                state.rows.take(2).map { it.title } shouldBe listOf("2026-12-01T00:00:00Z MMMM en", "2027-01-01T00:00:00Z yMMMM en")
                val show = state.rows.first().shows.single()
                show.date shouldBe "2026-12-28T00:00:00Z MMMd en"
                show.score shouldBe null
                upcomingRepository.fetchedLists() shouldBe MONTHS.take(2).map { UpcomingList.Month(it) }
                genreRepository.fetchedGenreSlugs() shouldBe emptyList()
            }
        }

    @Test
    fun `should request each month once given all months become visible with nothing stored`() = runTest(testDispatcher) {
        val presenter = buildComingSoonPresenter()

        presenter.state.test {
            advanceUntilIdle()
            MONTHS.forEach { month ->
                presenter.dispatch(VisibleRowsChanged(listOf("month:$month")))
                advanceUntilIdle()
            }

            upcomingRepository.fetchedLists() shouldBe MONTHS.map { UpcomingList.Month(it) }
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should remove a month given it has no shows after its load`() = runTest(testDispatcher) {
        val presenter = buildComingSoonPresenter()
        upcomingRepository.setUpcomingShowsOnFetch(emptyList(), UpcomingList.Month("2027-01"))

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows.map { it.id } shouldBe MONTHS.minus("2027-01").map { "month:$it" }
        }
    }

    @Test
    fun `should load only the failed month again given a retry of the page`() = runTest(testDispatcher) {
        val failed = UpcomingList.Month("2027-01")
        upcomingRepository.setFetchError(IllegalStateException("boom"), failed)
        val presenter = buildComingSoonPresenter()

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().rows[1].error shouldBe "mapped:boom"

            presenter.dispatch(RetrySection)
            advanceUntilIdle()

            upcomingRepository.fetchedLists().count { it == failed } shouldBe 2
            upcomingRepository.fetchedLists().size shouldBe 3
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should open the list of the month given See All is tapped`() = runTest(testDispatcher) {
        val navigator = TestNavigator()
        val presenter = buildComingSoonPresenter(navigator)

        navigator.test {
            presenter.dispatch(RowSeeAllClicked("month:2027-01"))
            awaitNavigateTo(UpcomingMonthRoute("2027-01"))
        }
    }

    @Test
    fun `should load only the months that were loaded again given a pull to refresh`() = runTest(testDispatcher) {
        val presenter = buildComingSoonPresenter()

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(RefreshSection)
            advanceUntilIdle()

            upcomingRepository.refreshedLists() shouldBe MONTHS.take(2).map { UpcomingList.Month(it) }
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should open the month on screen and then replace it given a refresh in the next month`() = runTest(testDispatcher) {
        val navigator = TestNavigator()
        val presenter = buildComingSoonPresenter(navigator)

        presenter.state.test {
            advanceUntilIdle()
            dateTimeProvider.setFakeToday(year = 2027, month = 1, day = 1)
            navigator.test {
                presenter.dispatch(RowSeeAllClicked("month:2026-12"))
                awaitNavigateTo(UpcomingMonthRoute("2026-12"))
            }
            presenter.dispatch(VisibleRowsChanged(listOf("month:2027-04")))
            advanceUntilIdle()
            upcomingRepository.fetchedLists() shouldNotContain UpcomingList.Month("2027-05")

            presenter.dispatch(RefreshSection)
            advanceUntilIdle()

            expectMostRecentItem().rows.map { it.id } shouldBe (MONTHS.drop(1) + "2027-05").map { "month:$it" }
            upcomingRepository.refreshedLists() shouldBe listOf("2027-01", "2027-04").map { UpcomingList.Month(it) }
        }
    }

    private fun buildComingSoonPresenter(navigator: Navigator = NoOpNavigator()): SectionBrowsePresenter {
        dateTimeProvider.setFakeToday(year = 2026, month = 12, day = 29)
        MONTHS.forEach { month ->
            upcomingRepository.setUpcomingShowsOnFetch(listOf(show(id = 1L).copy(firstAirDate = "$month-28")), UpcomingList.Month(month))
        }
        return buildPresenter(navigator = navigator, section = BrowseSection.COMING_SOON)
    }

    private fun buildPresenter(
        navigator: Navigator = NoOpNavigator(),
        section: BrowseSection = BrowseSection.TRENDING,
    ): SectionBrowsePresenter {
        return SectionBrowsePresenter(
            componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry().apply { resume() }),
            section = section,
            navigator = navigator,
            observeSectionRowsInteractor = ObserveSectionRowsInteractor(
                trendingShowsRepository = trendingRepository,
                popularShowsRepository = popularRepository,
                topRatedShowsRepository = topRatedRepository,
                upcomingShowsRepository = upcomingRepository,
                genreRepository = genreRepository,
                dateTimeProvider = dateTimeProvider,
            ),
            fetchSectionRowInteractor = FetchSectionRowInteractor(
                trendingShowsRepository = trendingRepository,
                popularShowsRepository = popularRepository,
                topRatedShowsRepository = topRatedRepository,
                upcomingShowsRepository = upcomingRepository,
                genreRepository = genreRepository,
                dispatchers = dispatchers,
            ),
            fetchGenresInteractor = FetchGenresInteractor(repository = genreRepository, dispatchers = dispatchers),
            localizer = FakeLocalizer(),
            formatterUtil = FakeFormatterUtil(),
            dateTimeProvider = dateTimeProvider,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> "mapped:${throwable.message}" },
            logger = FakeLogger(),
        )
    }

    private fun show(id: Long, voteAverage: Double = 8.0) = ShowEntity(
        showId = id,
        tmdbId = id,
        title = "Show $id",
        posterPath = "/poster-$id.jpg",
        backdropPath = "/backdrop-$id.jpg",
        voteAverage = voteAverage,
        inLibrary = false,
    )

    private companion object {
        private val MONTHS = listOf("2026-12", "2027-01", "2027-02", "2027-03", "2027-04")
        private val GENRES = listOf(
            TraktGenreEntity(slug = "action", name = "Action"),
            TraktGenreEntity(slug = "comedy", name = "Comedy"),
            TraktGenreEntity(slug = "drama", name = "Drama"),
            TraktGenreEntity(slug = "fantasy", name = "Fantasy"),
        )
    }
}
