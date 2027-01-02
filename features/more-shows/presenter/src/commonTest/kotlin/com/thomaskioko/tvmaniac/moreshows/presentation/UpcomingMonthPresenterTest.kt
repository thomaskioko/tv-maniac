package com.thomaskioko.tvmaniac.moreshows.presentation

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.testing.FakeUpcomingShowsRepository
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.i18n.testing.util.BaseLocalizerTest
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.util.testing.FakeDateTimeProvider
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class UpcomingMonthPresenterTest : BaseLocalizerTest() {

    private val testDispatcher = StandardTestDispatcher()
    private val upcomingShowsRepository = FakeUpcomingShowsRepository()
    private val dateTimeProvider = FakeDateTimeProvider()

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        dateTimeProvider.setFakeToday(year = 2026, month = 12, day = 29)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should show the month as the title and the start date of each show given the list opens`() = runTest(testDispatcher) {
        upcomingShowsRepository.setPagedShows(PagingData.from(listOf(show(id = 1))), JANUARY)
        val presenter = buildPresenter()

        advanceUntilIdle()

        val state = presenter.state.value
        state.categoryTitle shouldBe "2027-01-01T00:00:00Z yMMMM en"
        state.items.map { it.date } shouldBe listOf("2027-01-15T00:00:00Z MMMd en")
        state.items.map { it.year } shouldBe listOf(null)
    }

    @Test
    fun `should show the shows of the next page given the end of the list is visible`() = runTest(testDispatcher) {
        val presenter = buildPresenter()
        val pages = launch { pager(TwoPages()).flow.collect { upcomingShowsRepository.setPagedShows(it, JANUARY) } }
        advanceUntilIdle()
        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L, 3L)
        presenter.state.value.hasNextPage shouldBe true

        presenter.loadMore()
        advanceUntilIdle()

        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L, 3L, 4L, 5L, 6L)
        presenter.state.value.hasNextPage shouldBe false
        pages.cancel()
    }

    @Test
    fun `should show the next page given a retry after it failed`() = runTest(testDispatcher) {
        val presenter = buildPresenter()
        val source = TwoPages(nextPageErrors = 1)
        val pages = launch { pager(source).flow.collect { upcomingShowsRepository.setPagedShows(it, JANUARY) } }
        advanceUntilIdle()
        presenter.loadMore()
        advanceUntilIdle()
        presenter.state.value.appendError shouldBe "mapped:boom"
        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L, 3L)

        presenter.dispatch(RetryLoadMore)
        advanceUntilIdle()

        presenter.state.value.appendError shouldBe null
        presenter.state.value.items.map { it.showId } shouldBe listOf(1L, 2L, 3L, 4L, 5L, 6L)
        pages.cancel()
    }

    @Test
    fun `should show the shows given a refresh after an error`() = runTest(testDispatcher) {
        upcomingShowsRepository.setPagedShows(page(refresh = LoadState.Error(RuntimeException("boom"))), JANUARY)
        val presenter = buildPresenter()
        advanceUntilIdle()
        presenter.state.value.errorMessage shouldBe "mapped:boom"

        presenter.dispatch(DismissErrorMessage)
        presenter.state.value.errorMessage shouldBe null

        upcomingShowsRepository.setRefreshedShows(page(shows = listOf(show(id = 1))), JANUARY)
        presenter.dispatch(RefreshMoreShows)
        advanceUntilIdle()

        presenter.state.value.errorMessage shouldBe null
        presenter.state.value.items.map { it.showId } shouldBe listOf(1L)
    }

    @Test
    fun `should load the month again and wait for it given the list is pulled down`() = runTest(testDispatcher) {
        upcomingShowsRepository.setPagedShows(page(shows = listOf(show(id = 1))), JANUARY)
        val presenter = buildPresenter()
        advanceUntilIdle()
        upcomingShowsRepository.setRefreshedShows(page(refresh = LoadState.Loading), JANUARY)

        val pull = launch { presenter.refresh() }
        advanceUntilIdle()
        presenter.state.value.isRefreshLoading shouldBe true
        pull.isCompleted shouldBe false

        upcomingShowsRepository.setRefreshedShows(page(shows = listOf(show(id = 2))), JANUARY)
        advanceUntilIdle()

        pull.isCompleted shouldBe true
        presenter.state.value.isRefreshLoading shouldBe false
        presenter.state.value.items.map { it.showId } shouldBe listOf(2L)
    }

    @Test
    fun `should open the show and go back given a tap`() = runTest(testDispatcher) {
        val navigator = TestNavigator()
        val presenter = buildPresenter(navigator)

        navigator.test {
            presenter.dispatch(MoreShowClicked(42L))
            awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = 42L)))

            presenter.dispatch(MoreBackClicked)
            awaitNavigateBack()
        }
    }

    private fun buildPresenter(navigator: Navigator = NoOpNavigator()): UpcomingMonthPresenter = UpcomingMonthPresenter(
        componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry().apply { resume() }),
        isoMonth = JANUARY.isoMonth,
        navigator = navigator,
        upcomingShowsRepository = upcomingShowsRepository,
        localizer = FakeLocalizer(),
        formatterUtil = FakeFormatterUtil(),
        dateTimeProvider = dateTimeProvider,
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> "mapped:${throwable.message}" },
    )

    private fun pager(source: TwoPages) = Pager(
        config = PagingConfig(pageSize = 3, prefetchDistance = 1, initialLoadSize = 3, enablePlaceholders = false),
        pagingSourceFactory = { source },
    )

    private fun page(
        refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        shows: List<ShowEntity> = emptyList(),
    ): PagingData<ShowEntity> = PagingData.from(
        data = shows,
        sourceLoadStates = loadStates(refresh),
        mediatorLoadStates = loadStates(refresh),
    )

    private fun loadStates(refresh: LoadState) = LoadStates(
        refresh = refresh,
        prepend = LoadState.NotLoading(endOfPaginationReached = true),
        append = LoadState.NotLoading(endOfPaginationReached = true),
    )

    private class TwoPages(private var nextPageErrors: Int = 0) : PagingSource<Int, ShowEntity>() {
        override fun getRefreshKey(state: PagingState<Int, ShowEntity>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ShowEntity> {
            val page = params.key ?: 1
            if (page == 2 && nextPageErrors-- > 0) return LoadResult.Error(RuntimeException("boom"))
            val lastId = page * 3L
            return LoadResult.Page(
                data = (lastId - 2..lastId).map { show(id = it) },
                prevKey = null,
                nextKey = (page + 1).takeIf { it <= 2 },
            )
        }
    }

    private companion object {
        private val JANUARY = UpcomingList.Month("2027-01")

        private fun show(id: Long) = ShowEntity(
            showId = id,
            tmdbId = id,
            title = "Show $id",
            posterPath = null,
            inLibrary = false,
            year = "2027",
            firstAirDate = "2027-01-15",
        )
    }
}
