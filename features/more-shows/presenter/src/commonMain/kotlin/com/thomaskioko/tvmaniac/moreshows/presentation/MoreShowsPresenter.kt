package com.thomaskioko.tvmaniac.moreshows.presentation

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
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsRepository
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsRepository
import com.thomaskioko.tvmaniac.domain.startwatching.SyncStartWatchingInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.Category.POPULAR
import com.thomaskioko.tvmaniac.shows.api.model.Category.START_WATCHING
import com.thomaskioko.tvmaniac.shows.api.model.Category.TOP_RATED
import com.thomaskioko.tvmaniac.shows.api.model.Category.TRENDING_TODAY
import com.thomaskioko.tvmaniac.shows.api.model.Category.UPCOMING
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingRepository
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsRepository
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
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@NavDestination(
    route = MoreShowsRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@AssistedInject
public class MoreShowsPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val categoryId: Long,
    private val navigator: Navigator,
    private val popularShowsRepository: PopularShowsRepository,
    private val upcomingShowsRepository: UpcomingShowsRepository,
    private val trendingShowsRepository: TrendingShowsRepository,
    private val topRatedShowsRepository: TopRatedShowsRepository,
    private val startWatchingRepository: StartWatchingRepository,
    private val syncStartWatchingInteractor: SyncStartWatchingInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val localizer: Localizer,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val _state = MutableStateFlow(MoreShowsState())

    private var pagingJob: Job? = null

    private val showsPagingDataPresenter = object : PagingDataPresenter<TvShow>() {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<TvShow>) {
            updateItemsFromSnapshot()
        }
    }

    init {
        when (categoryId) {
            UPCOMING.id -> getUpcomingPagedList()
            TRENDING_TODAY.id -> getTrendingPagedList()
            POPULAR.id -> getPopularPagedList()
            TOP_RATED.id -> getTopRatedPagedList()
            START_WATCHING.id -> getStartWatching()
        }
        observeLoadStates()
        observePageUpdates()
    }

    public val state: StateFlow<MoreShowsState> = _state.asStateFlow()

    public val stateValue: Value<MoreShowsState> = state.asValue(coroutineScope)

    public fun dispatch(action: MoreShowsActions) {
        when (action) {
            is MoreShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            MoreBackClicked -> navigator.navigateBack()
            RefreshMoreShows -> {
                if (categoryId != START_WATCHING.id) {
                    pagingJob?.cancel()
                    _state.update { it.copy(isRefreshLoading = true) }
                }
                when (categoryId) {
                    UPCOMING.id -> getUpcomingPagedList(forceRefresh = true)
                    TRENDING_TODAY.id -> getTrendingPagedList(forceRefresh = true)
                    POPULAR.id -> getPopularPagedList(forceRefresh = true)
                    TOP_RATED.id -> getTopRatedPagedList(forceRefresh = true)
                    START_WATCHING.id -> refreshStartWatching()
                }
            }
            RetryLoadMore -> showsPagingDataPresenter.retry()
            DismissErrorMessage -> _state.update { it.copy(errorMessage = null) }
        }
    }

    public suspend fun refresh() {
        dispatch(RefreshMoreShows)
        coroutineScope.launch { state.first { !it.isRefreshLoading } }.join()
    }

    public fun onItemVisible(index: Int) {
        if (index in 0 until showsPagingDataPresenter.size) {
            showsPagingDataPresenter[index]
        }
    }

    public fun loadMore() {
        onItemVisible(showsPagingDataPresenter.size - 1)
    }

    private fun getPopularPagedList(forceRefresh: Boolean = false) {
        pagingJob = coroutineScope.launch {
            val pagingList: Flow<PagingData<TvShow>> =
                popularShowsRepository
                    .getPagedPopularShows(forceRefresh)
                    .mapToTvShow()
                    .cachedIn(coroutineScope)

            updateState(pagingList = pagingList, title = localizer.getString(StringResourceKey.LabelDiscoverPopular))
        }
    }

    private fun getUpcomingPagedList(forceRefresh: Boolean = false) {
        pagingJob = coroutineScope.launch {
            val pagingList: Flow<PagingData<TvShow>> =
                upcomingShowsRepository
                    .getPagedUpcomingShows(list = UpcomingList.Next, forceRefresh = forceRefresh)
                    .mapToTvShow()
                    .cachedIn(coroutineScope)

            updateState(pagingList = pagingList, title = localizer.getString(StringResourceKey.LabelDiscoverUpcoming))
        }
    }

    private fun getTrendingPagedList(forceRefresh: Boolean = false) {
        pagingJob = coroutineScope.launch {
            val pagingList: Flow<PagingData<TvShow>> =
                trendingShowsRepository
                    .getPagedTrendingShows(forceRefresh)
                    .mapToTvShow()
                    .cachedIn(coroutineScope)

            updateState(pagingList = pagingList, title = localizer.getString(StringResourceKey.LabelDiscoverTrendingToday))
        }
    }

    private fun getTopRatedPagedList(forceRefresh: Boolean = false) {
        pagingJob = coroutineScope.launch {
            val pagingList: Flow<PagingData<TvShow>> =
                topRatedShowsRepository
                    .getPagedTopRatedShows(forceRefresh)
                    .mapToTvShow()
                    .cachedIn(coroutineScope)

            updateState(pagingList = pagingList, title = localizer.getString(StringResourceKey.LabelDiscoverTopRated))
        }
    }

    private fun getStartWatching() {
        _state.update { it.copy(hasNextPage = false) }
        coroutineScope.launch {
            val pagingList: Flow<PagingData<TvShow>> =
                startWatchingRepository
                    .observeStartWatching()
                    .map { shows -> PagingData.from(shows.map { it.toTvShow() }) }

            updateState(pagingList = pagingList, title = localizer.getString(StringResourceKey.LabelStartWatching))
        }
    }

    private fun refreshStartWatching() {
        if (_state.value.isRefreshLoading) return
        _state.update { it.copy(isRefreshLoading = true) }
        coroutineScope.launch {
            syncStartWatchingInteractor(SyncStartWatchingInteractor.Param(forceRefresh = true)).onCompletion { cause ->
                if (cause != null) _state.update { it.copy(isRefreshLoading = false) }
            }.collect { status ->
                if (status is InvokeError) {
                    logger.error(LOG_TAG, "Start Watching refresh failed", status.throwable)
                }
                _state.update {
                    it.copy(
                        isRefreshLoading = status is InvokeStarted,
                        errorMessage = (status as? InvokeError)?.let { error ->
                            errorToStringMapper.mapError(error.throwable, ErrorAction.LoadShows)
                        },
                    )
                }
            }
        }
    }

    private suspend fun updateState(title: String, pagingList: Flow<PagingData<TvShow>>) {
        _state.update {
            it.copy(
                pagingDataFlow = pagingList,
                categoryTitle = title,
            )
        }

        pagingList.collectLatest { showsPagingDataPresenter.collectFrom(it) }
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

    private fun Flow<PagingData<ShowEntity>>.mapToTvShow(): Flow<PagingData<TvShow>> = map {
        it.map { show ->
            TvShow(
                tmdbId = show.tmdbId,
                showId = show.showId,
                title = show.title,
                posterImageUrl = show.posterPath,
                inLibrary = show.inLibrary,
                year = show.year?.takeIf { it.toIntOrNull() != null },
            )
        }
    }

    private fun StartWatchingShow.toTvShow(): TvShow = TvShow(
        tmdbId = tmdbId,
        showId = showId,
        title = title,
        posterImageUrl = posterPath,
        inLibrary = inLibrary,
        year = year?.takeIf { it.toIntOrNull() != null },
    )

    private companion object {
        private const val LOG_TAG = "MoreShowsPresenter"
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(categoryId: Long): MoreShowsPresenter
    }
}
