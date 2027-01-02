package com.thomaskioko.tvmaniac.core.paging

import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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

    @Test
    fun `should load each page given the stored shows change before a page load ends`() = runTest(dispatcher) {
        val presenter = object : PagingDataPresenter<ShowEntity>(mainContext = dispatcher) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<ShowEntity>) = Unit
        }
        val pages = launch {
            remotePagingFlow(
                config = CommonPagingConfig.pagingConfig,
                logger = FakeLogger(),
                source = "Shows",
                pagingSourceFactory = stored::pagingSource,
                fetch = { page ->
                    if (page > PAGES) {
                        FetchResult.Success(endOfPaginationReached = true)
                    } else {
                        stored.add(page)
                        delay(STORE_READ_TIME)
                        FetchResult.Success(endOfPaginationReached = false)
                    }
                },
            ).collectLatest { presenter.collectFrom(it) }
        }
        advanceUntilIdle()

        repeat(PAGES * 2) {
            presenter[presenter.size - 1]
            advanceUntilIdle()
        }

        presenter.size shouldBe PAGES * ROWS_IN_PAGE
        presenter[presenter.size - 1]?.showId shouldBe PAGES * ROWS_IN_PAGE
        pages.cancel()
    }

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
