package com.thomaskioko.tvmaniac.genreshows.presentation

import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.cachedIn
import androidx.paging.map
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.toImmutableList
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

@NavDestination(
    route = GenreShowsRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@AssistedInject
public class GenreShowsPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val param: GenreShowsParam,
    private val navigator: Navigator,
    private val genreRepository: GenreRepository,
    private val errorToStringMapper: ErrorToStringMapper,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val _state = MutableStateFlow(GenreShowsState(title = param.name))

    private var pagingJob: Job? = null

    private val pagingDataPresenter = object : PagingDataPresenter<GenreShow>() {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<GenreShow>) {
            updateItemsFromSnapshot()
        }
    }

    init {
        loadGenreShows()
        observeLoadStates()
        observePageUpdates()
    }

    public val state: StateFlow<GenreShowsState> = _state.asStateFlow()

    public val stateValue: Value<GenreShowsState> = state.asValue(coroutineScope)

    public fun dispatch(action: GenreShowsAction) {
        when (action) {
            is GenreShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            GenreShowsBackClicked -> navigator.navigateBack()
            RefreshGenreShows -> {
                pagingJob?.cancel()
                _state.update { it.copy(isRefreshLoading = true) }
                loadGenreShows(forceRefresh = true)
            }
            RetryGenreShowsLoadMore -> pagingDataPresenter.retry()
            DismissGenreShowsError -> _state.update { it.copy(errorMessage = null) }
        }
    }

    public suspend fun refresh() {
        dispatch(RefreshGenreShows)
        coroutineScope.launch { state.first { !it.isRefreshLoading } }.join()
    }

    public fun onItemVisible(index: Int) {
        if (index in 0 until pagingDataPresenter.size) {
            pagingDataPresenter[index]
        }
    }

    public fun loadMore() {
        onItemVisible(pagingDataPresenter.size - 1)
    }

    private fun loadGenreShows(forceRefresh: Boolean = false) {
        pagingJob = coroutineScope.launch {
            val pagingList: Flow<PagingData<GenreShow>> = genreRepository
                .getPagedGenreShows(slug = param.slug, category = param.category.toGenreShowCategory(), forceRefresh = forceRefresh)
                .mapToGenreShow()
                .cachedIn(coroutineScope)

            _state.update { it.copy(pagingDataFlow = pagingList) }

            pagingList.collectLatest { pagingDataPresenter.collectFrom(it) }
        }
    }

    private fun updateItemsFromSnapshot() {
        val snapshot = pagingDataPresenter.snapshot()
        val newItems = snapshot.filterNotNull().toImmutableList()
        val isStillLoading = newItems.size < snapshot.size
        _state.update { current ->
            when {
                snapshot.placeholdersBefore > 0 -> {
                    pagingDataPresenter[snapshot.placeholdersBefore - 1]
                    current
                }
                current.items == newItems -> current
                isStillLoading && newItems.size < current.items.size -> {
                    if (newItems.isNotEmpty()) {
                        pagingDataPresenter[newItems.size - 1]
                    }
                    current
                }
                else -> current.copy(items = newItems)
            }
        }
    }

    private fun observeLoadStates() {
        coroutineScope.launch {
            pagingDataPresenter.loadStateFlow.collectLatest { loadStates ->
                loadStates ?: return@collectLatest
                _state.update {
                    it.copy(
                        isRefreshLoading = loadStates.isRefreshing(wasRefreshing = it.isRefreshLoading),
                        isAppendLoading = loadStates.append is LoadState.Loading,
                        hasNextPage = !loadStates.append.endOfPaginationReached,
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
            pagingDataPresenter.onPagesUpdatedFlow.collect {
                val loadStates = pagingDataPresenter.loadStateFlow.value ?: return@collect
                _state.update { it.copy(isRefreshLoading = loadStates.isRefreshing(wasRefreshing = it.isRefreshLoading)) }
            }
        }
    }

    private fun CombinedLoadStates.isRefreshing(wasRefreshing: Boolean): Boolean =
        refresh is LoadState.Loading || (wasRefreshing && source.refresh is LoadState.Loading)

    private fun Flow<PagingData<ShowEntity>>.mapToGenreShow(): Flow<PagingData<GenreShow>> = map { pagingData ->
        pagingData.map { show ->
            GenreShow(
                tmdbId = show.tmdbId,
                showId = show.showId,
                title = show.title,
                posterImageUrl = show.posterPath,
                inLibrary = show.inLibrary,
                year = show.year?.takeIf { it.toIntOrNull() != null },
            )
        }
    }

    private fun GenreShowsListType.toGenreShowCategory(): GenreShowCategory = when (this) {
        GenreShowsListType.POPULAR -> GenreShowCategory.POPULAR
        GenreShowsListType.TRENDING -> GenreShowCategory.TRENDING
        GenreShowsListType.TOP_RATED -> GenreShowCategory.TOP_RATED
        GenreShowsListType.MOST_WATCHED -> GenreShowCategory.MOST_WATCHED
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: GenreShowsParam): GenreShowsPresenter
    }
}
