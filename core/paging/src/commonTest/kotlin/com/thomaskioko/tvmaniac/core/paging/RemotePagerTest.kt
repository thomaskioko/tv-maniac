package com.thomaskioko.tvmaniac.core.paging

import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class RemotePagerTest {

    private val dispatcher = StandardTestDispatcher()
    private val stored = StoredShows()
    private val presenter = object : PagingDataPresenter<ShowEntity>(mainContext = dispatcher) {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<ShowEntity>) = Unit
    }

    @Test
    fun `should load each page given the stored shows change before a page load ends`() = runTest(dispatcher) {
        val pages = launch { pages().collectLatest { presenter.collectFrom(it) } }
        advanceUntilIdle()

        repeat(PAGES * 2) {
            presenter[presenter.size - 1]
            advanceUntilIdle()
        }

        presenter.size shouldBe PAGES * ROWS_IN_PAGE
        presenter[presenter.size - 1]?.showId shouldBe PAGES * ROWS_IN_PAGE
        pages.cancel()
    }

    @Test
    fun `should show a change of a stored show given the next page still loads`() = runTest(dispatcher) {
        val pages = launch {
            pages(beforeStore = { page -> if (page == 2L) awaitCancellation() }).collectLatest { presenter.collectFrom(it) }
        }
        advanceUntilIdle()
        presenter[0]?.inLibrary shouldBe false

        stored.addToLibrary()
        advanceUntilIdle()

        presenter[0]?.inLibrary shouldBe true
        pages.cancel()
    }

    @Test
    fun `should show all stored shows given the next page still loads`() = runTest(dispatcher) {
        (1L..PAGES).forEach { stored.add(it) }
        val pages = launch {
            pages(beforeStore = { page -> if (page > PAGES) awaitCancellation() }).collectLatest { presenter.collectFrom(it) }
        }
        advanceUntilIdle()
        repeat(PAGES) {
            presenter[presenter.size - 1]
            advanceUntilIdle()
        }

        stored.addToLibrary()
        advanceUntilIdle()
        repeat(PAGES) {
            presenter[it * ROWS_IN_PAGE]
            advanceUntilIdle()
        }

        presenter[PAGES * ROWS_IN_PAGE - 1]?.inLibrary shouldBe true
        pages.cancel()
    }

    private fun pages(beforeStore: suspend (page: Long) -> Unit = {}): Flow<PagingData<ShowEntity>> = remotePagingFlow(
        config = CommonPagingConfig.pagingConfig,
        logger = FakeLogger(),
        source = "Shows",
        pagingSourceFactory = stored::pagingSource,
        fetch = { page ->
            beforeStore(page)
            if (page <= PAGES) stored.add(page)
            delay(STORE_READ_TIME)
            FetchResult.Success(endOfPaginationReached = page > PAGES)
        },
    )

    private companion object {
        const val PAGES = 8
        const val ROWS_IN_PAGE = 15
        val STORE_READ_TIME = 50.milliseconds
    }

    private class StoredShows {
        private val shows = mutableListOf<ShowEntity>()
        private val sources = mutableListOf<PagingSource<Int, ShowEntity>>()

        fun add(page: Long) {
            val lastId = page * ROWS_IN_PAGE
            shows.removeAll { it.page == page }
            shows += (lastId - ROWS_IN_PAGE + 1..lastId).map {
                ShowEntity(showId = it, tmdbId = it, page = page, title = "Show $it", posterPath = null, inLibrary = false)
            }
            invalidate()
        }

        fun addToLibrary() {
            shows.indices.forEach { shows[it] = shows[it].copy(inLibrary = true) }
            invalidate()
        }

        private fun invalidate() {
            sources.toList().also { sources.clear() }.forEach { it.invalidate() }
        }

        fun pagingSource(): PagingSource<Int, ShowEntity> = object : PagingSource<Int, ShowEntity>() {
            override val jumpingSupported = true

            override fun getRefreshKey(state: PagingState<Int, ShowEntity>): Int? =
                state.anchorPosition?.let { maxOf(0, it - state.config.initialLoadSize / 2) }

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ShowEntity> {
                val offset = when (params) {
                    is LoadParams.Prepend -> maxOf(0, params.key - params.loadSize)
                    else -> params.key ?: 0
                }
                val data = shows.drop(offset).take(params.loadSize)
                val end = offset + data.size
                return LoadResult.Page(
                    data = data,
                    prevKey = offset.takeIf { it > 0 },
                    nextKey = end.takeIf { it < shows.size },
                    itemsBefore = offset,
                    itemsAfter = shows.size - end,
                )
            }
        }.also { sources += it }
    }
}
