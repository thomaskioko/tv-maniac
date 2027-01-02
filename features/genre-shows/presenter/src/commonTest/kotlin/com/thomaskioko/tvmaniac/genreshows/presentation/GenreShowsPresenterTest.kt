package com.thomaskioko.tvmaniac.genreshows.presentation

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
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class GenreShowsPresenterTest {

    private val testDispatcher = StandardTestDispatcher()
    private val genreRepository = FakeGenreRepository()

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should title the screen with the genre name given the route param`() = runTest {
        val presenter = buildPresenter()

        presenter.state.test {
            awaitItem().title shouldBe "Drama"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should expose mapped error message given refresh fails`() = runTest {
        genreRepository.setPagedGenreShows(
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
    fun `should navigate to show details given a show is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(GenreShowClicked(showId = 42L))

            awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = 42L)))
        }
    }

    @Test
    fun `should navigate back given back is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val presenter = buildPresenter(navigator = testNavigator)

        testNavigator.test {
            presenter.dispatch(GenreShowsBackClicked)

            awaitNavigateBack()
        }
    }

    @Test
    fun `should ignore a visible item past the end given the list became shorter`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1))))
        testDispatcher.scheduler.advanceUntilIdle()

        shouldNotThrowAny { presenter.onItemVisible(index = 1) }
    }

    @Test
    fun `should show the year of a show given it is a number`() = runTest {
        val storedYears = listOf("2024", null, "--", "TBA")
        genreRepository.setPagedGenreShows(PagingData.from(storedYears.map { show(id = 1).copy(year = it) }))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.year } shouldBe listOf("2024", null, null, null)
    }

    @Test
    fun `should drop a show from the page given it leaves the genre`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should keep the shows on the page given the new page is still loading`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1)), placeholdersAfter = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should keep the shows on the page given the start of the new page is still loading`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 2), show(id = 3)), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)
    }

    @Test
    fun `should show the new first show given the start of the page loads later`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        val pages = launch(testDispatcher) {
            Pager(PagingConfig(pageSize = 1, prefetchDistance = 0, initialLoadSize = 2), initialKey = 1) {
                OffsetSource(listOf(show(id = 3), show(id = 1), show(id = 2)))
            }.flow.collect { genreRepository.setPagedGenreShows(it) }
        }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(3L, 1L, 2L)
        pages.cancel()
    }

    @Test
    fun `should keep the shows until the next page given the new page has no loaded shows`() = runTest {
        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1), show(id = 2))))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        genreRepository.setPagedGenreShows(PagingData.from(emptyList(), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L)

        genreRepository.setPagedGenreShows(PagingData.from(listOf(show(id = 1))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should stop loading given a refresh loads the same shows`() = runTest {
        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(RefreshGenreShows)

        presenter.state.value.isRefreshLoading shouldBe true
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.state.value.isRefreshLoading shouldBe false
    }

    @Test
    fun `should wait for the forced refresh given the list is pulled down`() = runTest {
        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        presenter.state.value.isRefreshLoading shouldBe false

        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe false

        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false), shows = listOf(show(id = 2))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(2L)
        presenter.state.value.isRefreshLoading shouldBe false
        pull.isCompleted shouldBe true
    }

    @Test
    fun `should keep loading given an old page arrives during a pull`() = runTest {
        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false), shows = listOf(show(id = 3))))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe true
        pull.isCompleted shouldBe false

        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
    }

    @Test
    fun `should keep loading given the request of a pull has not started`() = runTest {
        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.Loading, request = LoadState.NotLoading(endOfPaginationReached = false)))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.isRefreshLoading shouldBe true
        pull.isCompleted shouldBe false

        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
    }

    @Test
    fun `should stop waiting given the screen closes during a pull`() = runTest {
        val lifecycle = LifecycleRegistry()
        genreRepository.setPagedGenreShows(page(refresh = LoadState.NotLoading(endOfPaginationReached = false)))
        val presenter = buildPresenter(lifecycle = lifecycle)
        testDispatcher.scheduler.advanceUntilIdle()
        genreRepository.setRefreshedGenreShows(page(refresh = LoadState.Loading))
        val pull = launch(testDispatcher) { presenter.refresh() }
        testDispatcher.scheduler.advanceUntilIdle()
        pull.isCompleted shouldBe false

        lifecycle.destroy()
        testDispatcher.scheduler.advanceUntilIdle()

        pull.isCompleted shouldBe true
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

    private fun show(id: Long) = ShowEntity(
        showId = id,
        tmdbId = id,
        inLibrary = false,
        posterPath = null,
        title = "Show $id",
    )

    private fun buildPresenter(
        navigator: Navigator = NoOpNavigator(),
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
    ): GenreShowsPresenter = GenreShowsPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle),
        param = GenreShowsParam(slug = "drama", name = "Drama", category = GenreShowsListType.POPULAR),
        navigator = navigator,
        genreRepository = genreRepository,
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> "mapped:${throwable.message}" },
    ).also { lifecycle.resume() }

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
