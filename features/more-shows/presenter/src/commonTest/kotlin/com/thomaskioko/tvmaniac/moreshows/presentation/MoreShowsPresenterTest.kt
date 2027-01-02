package com.thomaskioko.tvmaniac.moreshows.presentation

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.popularshows.testing.FakePopularShowsRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.topratedshows.testing.FakeTopRatedShowsRepository
import com.thomaskioko.tvmaniac.data.trendingshows.testing.FakeTrendingShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.data.watchproviders.testing.FakeWatchProviderRepository
import com.thomaskioko.tvmaniac.domain.showdetails.ShowMetadataSyncHelper
import com.thomaskioko.tvmaniac.domain.showdetails.SyncShowMetadataInteractor
import com.thomaskioko.tvmaniac.domain.startwatching.SyncStartWatchingInteractor
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import com.thomaskioko.tvmaniac.shows.api.model.Category.POPULAR
import com.thomaskioko.tvmaniac.shows.api.model.Category.START_WATCHING
import com.thomaskioko.tvmaniac.shows.api.model.Category.TOP_RATED
import com.thomaskioko.tvmaniac.shows.api.model.Category.TRENDING_TODAY
import com.thomaskioko.tvmaniac.shows.api.model.Category.UPCOMING
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import com.thomaskioko.tvmaniac.startwatching.testing.FakeStartWatchingRepository
import com.thomaskioko.tvmaniac.startwatching.testing.FakeStartWatchingRepository.SyncInvocation
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

class MoreShowsPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val popularShowsRepository = FakePopularShowsRepository()
    private val upcomingShowsRepository = FakeUpcomingShowsRepository()
    private val trendingShowsRepository = FakeTrendingShowsRepository()
    private val topRatedShowsRepository = FakeTopRatedShowsRepository()
    private val startWatchingRepository = FakeStartWatchingRepository()
    private val logger = FakeLogger()
    private val localizer = FakeLocalizer()

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should expose mapped error message given refresh fails`() = runTest {
        popularShowsRepository.setPagedShows(
            PagingData.from(
                data = emptyList(),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.Error(RuntimeException("boom")),
                    prepend = LoadState.NotLoading(endOfPaginationReached = true),
                    append = LoadState.NotLoading(endOfPaginationReached = true),
                ),
            ),
        )
        val presenter = buildPresenter()

        presenter.state.test {
            var state = awaitItem()
            while (state.errorMessage == null) {
                state = awaitItem()
            }

            state.errorMessage shouldBe "mapped:boom"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show each show in start watching given the start watching category`() = runTest {
        startWatchingRepository.setStartWatchingShows(listOf(startWatchingShow(id = 1), startWatchingShow(id = 2)))
        val presenter = buildPresenter(categoryId = START_WATCHING.id)

        presenter.state.test {
            awaitItem().hasNextPage shouldBe false

            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()

            state.categoryTitle shouldBe localizer.getString(StringResourceKey.LabelStartWatching)
            state.items.map { it.title } shouldBe listOf("Show 1", "Show 2")
            state.items.map { it.showId } shouldBe listOf(1L, 2L)
            state.items.map { it.year } shouldBe listOf("2024", "2024")
            state.hasNextPage shouldBe false
        }
    }

    @Test
    fun `should show the title that Discover uses given each category`() = runTest {
        val expectedTitles = mapOf(
            POPULAR to StringResourceKey.LabelDiscoverPopular,
            UPCOMING to StringResourceKey.LabelDiscoverUpcoming,
            TRENDING_TODAY to StringResourceKey.LabelDiscoverTrendingToday,
            TOP_RATED to StringResourceKey.LabelDiscoverTopRated,
            START_WATCHING to StringResourceKey.LabelStartWatching,
        )
        val presenters = expectedTitles.mapValues { (category, _) -> buildPresenter(categoryId = category.id, localizer = KeyLocalizer) }
        testDispatcher.scheduler.advanceUntilIdle()

        fun titles() = presenters.mapValues { (_, presenter) -> presenter.state.value.categoryTitle }
        titles() shouldBe expectedTitles.mapValues { (_, key) -> KeyLocalizer.getString(key) }

        presenters.values.forEach { it.dispatch(RefreshMoreShows) }
        testDispatcher.scheduler.advanceUntilIdle()
        titles() shouldBe expectedTitles.mapValues { (_, key) -> KeyLocalizer.getString(key) }
    }

    @Test
    fun `should show the year of a show given it is a number`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(storedYears.map { show(id = 1).copy(year = it) }))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.year } shouldBe listOf("2024", null, null, null)
    }

    @Test
    fun `should remove a show from the list given the show leaves start watching`() = runTest {
        startWatchingRepository.setStartWatchingShows(listOf(startWatchingShow(id = 1), startWatchingShow(id = 2)))
        val presenter = buildPresenter(categoryId = START_WATCHING.id)

        presenter.state.test {
            skipItems(1) // initial state before the shows load
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem().items.map { it.title } shouldBe listOf("Show 1", "Show 2")

            startWatchingRepository.setStartWatchingShows(listOf(startWatchingShow(id = 1)))
            testDispatcher.scheduler.advanceUntilIdle()

            expectMostRecentItem().items.map { it.title } shouldBe listOf("Show 1")
        }
    }

    @Test
    fun `should ignore a visible item past the end given the list became shorter`() = runTest {
        startWatchingRepository.setStartWatchingShows(listOf(startWatchingShow(id = 1), startWatchingShow(id = 2)))
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()
        startWatchingRepository.setStartWatchingShows(listOf(startWatchingShow(id = 1)))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.onItemVisible(index = 1)

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should not load more given the list is empty`() = runTest {
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.loadMore()

        presenter.state.value.items shouldBe emptyList()
    }

    @Test
    fun `should force a sync given start watching is refreshed`() = runTest {
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        startWatchingRepository.syncInvocations().shouldBeEmpty()
        presenter.dispatch(RefreshMoreShows)
        testDispatcher.scheduler.advanceUntilIdle()

        startWatchingRepository.syncInvocations() shouldBe listOf(SyncInvocation(forceRefresh = true))
        presenter.state.value.isRefreshLoading shouldBe false
        presenter.state.value.errorMessage shouldBe null
    }

    @Test
    fun `should show loading and sync once given start watching is refreshed twice`() = runTest {
        startWatchingRepository.setSyncBehavior { delay(1.seconds) }
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(RefreshMoreShows)
        presenter.dispatch(RefreshMoreShows)
        testDispatcher.scheduler.runCurrent()
        presenter.state.value.isRefreshLoading shouldBe true
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe false
        startWatchingRepository.syncInvocations() shouldBe listOf(SyncInvocation(forceRefresh = true))
    }

    @Test
    fun `should stop loading and show no error given the start watching sync is cancelled`() = runTest {
        startWatchingRepository.setSyncError(CancellationException("cancelled"))
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(RefreshMoreShows)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe false
        presenter.state.value.errorMessage shouldBe null
    }

    @Test
    fun `should show an error given the start watching sync fails`() = runTest {
        val syncError = RuntimeException("boom")
        startWatchingRepository.setSyncError(syncError)
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(RefreshMoreShows)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.errorMessage shouldBe "mapped:boom"
        presenter.state.value.isRefreshLoading shouldBe false
        logger.recordedErrors.map { it.throwable } shouldBe listOf(syncError)
    }

    @Test
    fun `should drop a show from the page given it leaves the category`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should keep the shows on the page given the new page is still loading`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1)), placeholdersAfter = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should keep the shows on the page given the start of the new page is still loading`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 2), show(id = 3)), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should show the new first show given the start of the page loads later`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        val pages = launch(testDispatcher) {
            Pager(PagingConfig(pageSize = 1, prefetchDistance = 0, initialLoadSize = 2), initialKey = 1) {
                OffsetSource(listOf(show(id = 3), show(id = 1), show(id = 2)))
            }.flow.collect { popularShowsRepository.setPagedShows(it) }
        }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(3L, 1L, 2L)
        pages.cancel()
    }

    @Test
    fun `should keep the shows until the next page given the new page has no loaded shows`() = runTest {
        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        popularShowsRepository.setPagedShows(PagingData.from(emptyList(), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)

        popularShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    private val storedYears = listOf("2024", null, "--", "TBA")

    private fun show(id: Long) = ShowEntity(
        showId = id,
        tmdbId = id,
        inLibrary = false,
        posterPath = null,
        title = "Show $id",
    )

    @Test
    fun `should stop loading given a refresh loads the same shows`() = runTest {
        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(RefreshMoreShows)

        presenter.state.value.isRefreshLoading shouldBe true
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.state.value.isRefreshLoading shouldBe false
    }

    @Test
    fun `should wait for the forced refresh given the list is pulled down`() = runTest {
        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.state.value.isRefreshLoading shouldBe false

        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe false

        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false), shows = listOf(show(id = 2))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(2L)
        presenter.state.value.isRefreshLoading shouldBe false
        pull.isCompleted shouldBe true
    }

    @Test
    fun `should keep loading given an old page arrives during a pull`() = runTest {
        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()
        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false), shows = listOf(show(id = 3))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe true
        pull.isCompleted shouldBe false

        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
    }

    @Test
    fun `should keep loading given the request of a pull has not started`() = runTest {
        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(categoryId = POPULAR.id)
        testDispatcher.scheduler.advanceUntilIdle()
        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.Loading, request = LoadState.NotLoading(endOfPaginationReached = false)))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe true
        pull.isCompleted shouldBe false

        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
    }

    @Test
    fun `should stop waiting given the screen closes during a pull`() = runTest {
        val lifecycle = LifecycleRegistry()
        popularShowsRepository.setPagedShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(categoryId = POPULAR.id, lifecycle = lifecycle)
        testDispatcher.scheduler.advanceUntilIdle()
        popularShowsRepository.setRefreshedShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()
        pull.isCompleted shouldBe false

        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
    }

    @Test
    fun `should wait for the sync given start watching is pulled down`() = runTest {
        startWatchingRepository.setSyncBehavior { delay(1.seconds) }
        val presenter = buildPresenter(categoryId = START_WATCHING.id)
        testDispatcher.scheduler.advanceUntilIdle()

        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.runCurrent()
        pull.isCompleted shouldBe false
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
        presenter.state.value.isRefreshLoading shouldBe false
    }

    private fun page(
        refresh: LoadState,
        shows: List<ShowEntity> = listOf(show(id = 1)),
        request: LoadState = refresh,
    ): PagingData<ShowEntity> = PagingData.from(
        data = shows,
        sourceLoadStates = LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = LoadState.NotLoading(endOfPaginationReached = true),
        ),
        mediatorLoadStates = LoadStates(
            refresh = request,
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = LoadState.NotLoading(endOfPaginationReached = true),
        ),
    )

    private fun startWatchingShow(id: Long) = StartWatchingShow(
        showId = id,
        tmdbId = id * 10,
        title = "Show $id",
        posterPath = "/poster$id.jpg",
        year = "2024",
        inLibrary = true,
    )

    private fun buildPresenter(
        categoryId: Long = POPULAR.id,
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        localizer: Localizer = this.localizer,
    ): MoreShowsPresenter = MoreShowsPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        categoryId = categoryId,
        navigator = NoOpNavigator(),
        popularShowsRepository = popularShowsRepository,
        upcomingShowsRepository = upcomingShowsRepository,
        trendingShowsRepository = trendingShowsRepository,
        topRatedShowsRepository = topRatedShowsRepository,
        startWatchingRepository = startWatchingRepository,
        syncStartWatchingInteractor = SyncStartWatchingInteractor(
            startWatchingRepository = startWatchingRepository,
            watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository(),
            syncShowMetadataInteractor = SyncShowMetadataInteractor(
                showDetailsRepository = FakeShowDetailsRepository(),
                seasonDetailsRepository = FakeSeasonDetailsRepository(),
                watchProviderRepository = FakeWatchProviderRepository(),
                dispatchers = dispatchers,
            ),
            showMetadataSyncHelper = ShowMetadataSyncHelper(FakeEpisodeRepository()),
            dispatchers = dispatchers,
            logger = logger,
        ),
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> "mapped:${throwable.message}" },
        localizer = localizer,
        logger = logger,
    ).also { lifecycle.resume() }

    private object KeyLocalizer : Localizer by FakeLocalizer() {
        override fun getString(key: StringResourceKey): String = "key:$key"
    }

    private class OffsetSource(private val shows: List<ShowEntity>) : PagingSource<Int, ShowEntity>() {
        override fun getRefreshKey(state: PagingState<Int, ShowEntity>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ShowEntity> {
            val key = params.key ?: 0
            val start = if (params is LoadParams.Prepend) maxOf(0, key - params.loadSize) else key
            val end = if (params is LoadParams.Prepend) key else minOf(shows.size, key + params.loadSize)
            return LoadResult.Page(
                data = shows.subList(start, end),
                prevKey = start.takeIf { it > 0 },
                nextKey = end.takeIf { it < shows.size },
                itemsBefore = start,
                itemsAfter = shows.size - end,
            )
        }
    }
}
