package com.thomaskioko.tvmaniac.moreshows.presentation

import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.cachedIn
import androidx.paging.map
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PagedShows(
    private val coroutineScope: CoroutineScope,
    private val errorToStringMapper: ErrorToStringMapper,
) {
    private val _state = MutableStateFlow(MoreShowsState())

    private var pagingJob: Job? = null
    private var hasPages = true

    private val showsPagingDataPresenter = object : PagingDataPresenter<TvShow>() {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<TvShow>) {
            updateItemsFromSnapshot()
        }
    }

    val state: StateFlow<MoreShowsState> = _state.asStateFlow()

    init {
        observeLoadStates()
        observePageUpdates()
    }

    fun load(
        title: String,
        pages: Flow<PagingData<ShowEntity>>,
        isRefresh: Boolean,
        transform: (ShowEntity) -> TvShow = { it.toTvShow() },
    ) {
        if (isRefresh) {
            pagingJob?.cancel()
            _state.update { it.copy(isRefreshLoading = true) }
        }
        show(title = title, pages = pages.map { page -> page.map { transform(it) } }.cachedIn(coroutineScope))
    }

    fun showAll(title: String, shows: Flow<List<TvShow>>) {
        hasPages = false
        _state.update { it.copy(hasNextPage = false) }
        show(title = title, pages = shows.map { PagingData.from(it) })
    }

    private fun show(title: String, pages: Flow<PagingData<TvShow>>) {
        pagingJob = coroutineScope.launch {
            _state.update { it.copy(pagingDataFlow = pages, categoryTitle = title) }
            pages.collectLatest { showsPagingDataPresenter.collectFrom(it) }
        }
    }

    fun update(transform: (MoreShowsState) -> MoreShowsState) {
        _state.update(transform)
    }

    suspend fun awaitRefresh() {
        coroutineScope.launch { state.first { !it.isRefreshLoading } }.join()
    }

    fun onItemVisible(index: Int) {
        if (index in 0 until showsPagingDataPresenter.size) {
            showsPagingDataPresenter[index]
        }
    }

    fun loadMore() {
        onItemVisible(showsPagingDataPresenter.size - 1)
    }

    fun retry() {
        showsPagingDataPresenter.retry()
    }

    private fun updateItemsFromSnapshot() {
        val snapshot = showsPagingDataPresenter.snapshot()
        val newItems = snapshot.filterNotNull().toImmutableList()
        val isStillLoading = newItems.size < snapshot.size
        _state.update { current ->
            when {
                snapshot.placeholdersBefore > 0 -> {
                    showsPagingDataPresenter[snapshot.placeholdersBefore - 1]
                    current
                }
                current.items == newItems -> current
                isStillLoading && newItems.size < current.items.size -> {
                    if (newItems.isNotEmpty()) {
                        showsPagingDataPresenter[newItems.size - 1]
                    }
                    current
                }
                else -> current.copy(items = newItems)
            }
        }
    }

    private fun observeLoadStates() {
        coroutineScope.launch {
            showsPagingDataPresenter.loadStateFlow.collectLatest { loadStates ->
                loadStates ?: return@collectLatest
                _state.update {
                    it.copy(
                        isRefreshLoading = loadStates.isRefreshing(wasRefreshing = it.isRefreshLoading),
                        isAppendLoading = loadStates.append is LoadState.Loading,
                        hasNextPage = hasPages && !loadStates.append.endOfPaginationReached,
                        appendError = (loadStates.append as? LoadState.Error)?.let { error ->
                            errorToStringMapper.mapError(error.error, ErrorAction.LoadShows)
                        },
                        errorMessage = (loadStates.refresh as? LoadState.Error)?.let { error ->
                            errorToStringMapper.mapError(error.error, ErrorAction.LoadShows)
                        },
                    )
                }
            }
        }
    }

    private fun observePageUpdates() {
        coroutineScope.launch {
            showsPagingDataPresenter.onPagesUpdatedFlow.collect {
                val loadStates = showsPagingDataPresenter.loadStateFlow.value ?: return@collect
                _state.update { it.copy(isRefreshLoading = loadStates.isRefreshing(wasRefreshing = it.isRefreshLoading)) }
            }
        }
    }

    private fun CombinedLoadStates.isRefreshing(wasRefreshing: Boolean): Boolean =
        refresh is LoadState.Loading || (wasRefreshing && source.refresh is LoadState.Loading)
}

internal fun ShowEntity.toTvShow(): TvShow = TvShow(
    tmdbId = tmdbId,
    showId = showId,
    title = title,
    posterImageUrl = posterPath,
    inLibrary = inLibrary,
    year = year?.takeIf { it.toIntOrNull() != null },
)
