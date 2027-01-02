package com.thomaskioko.tvmaniac.moreshows.presentation

import androidx.paging.PagingData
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
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingRepository
import com.thomaskioko.tvmaniac.startwatching.api.StartWatchingShow
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsRepository
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.StateFlow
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
    private val trendingShowsRepository: TrendingShowsRepository,
    private val topRatedShowsRepository: TopRatedShowsRepository,
    private val startWatchingRepository: StartWatchingRepository,
    private val syncStartWatchingInteractor: SyncStartWatchingInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val localizer: Localizer,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val pagedShows = PagedShows(coroutineScope = coroutineScope, errorToStringMapper = errorToStringMapper)

    init {
        when (categoryId) {
            TRENDING_TODAY.id -> getTrendingPagedList()
            POPULAR.id -> getPopularPagedList()
            TOP_RATED.id -> getTopRatedPagedList()
            START_WATCHING.id -> getStartWatching()
        }
    }

    public val state: StateFlow<MoreShowsState> = pagedShows.state

    public val stateValue: Value<MoreShowsState> = state.asValue(coroutineScope)

    public fun dispatch(action: MoreShowsActions) {
        when (action) {
            is MoreShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            MoreBackClicked -> navigator.navigateBack()
            RefreshMoreShows -> {
                when (categoryId) {
                    TRENDING_TODAY.id -> getTrendingPagedList(forceRefresh = true)
                    POPULAR.id -> getPopularPagedList(forceRefresh = true)
                    TOP_RATED.id -> getTopRatedPagedList(forceRefresh = true)
                    START_WATCHING.id -> refreshStartWatching()
                }
            }
            RetryLoadMore -> pagedShows.retry()
            DismissErrorMessage -> pagedShows.update { it.copy(errorMessage = null) }
        }
    }

    public suspend fun refresh() {
        dispatch(RefreshMoreShows)
        pagedShows.awaitRefresh()
    }

    public fun onItemVisible(index: Int) {
        pagedShows.onItemVisible(index)
    }

    public fun loadMore() {
        pagedShows.loadMore()
    }

    private fun getPopularPagedList(forceRefresh: Boolean = false) {
        pagedShows.load(
            title = localizer.getString(StringResourceKey.LabelDiscoverPopular),
            pages = popularShowsRepository.getPagedPopularShows(forceRefresh),
            isRefresh = forceRefresh,
        )
    }

    private fun getTrendingPagedList(forceRefresh: Boolean = false) {
        pagedShows.load(
            title = localizer.getString(StringResourceKey.LabelDiscoverTrendingToday),
            pages = trendingShowsRepository.getPagedTrendingShows(forceRefresh),
            isRefresh = forceRefresh,
        )
    }

    private fun getTopRatedPagedList(forceRefresh: Boolean = false) {
        pagedShows.load(
            title = localizer.getString(StringResourceKey.LabelDiscoverTopRated),
            pages = topRatedShowsRepository.getPagedTopRatedShows(forceRefresh),
            isRefresh = forceRefresh,
        )
    }

    private fun getStartWatching() {
        pagedShows.update { it.copy(hasNextPage = false) }
        pagedShows.show(
            title = localizer.getString(StringResourceKey.LabelStartWatching),
            pages = startWatchingRepository.observeStartWatching().map { shows -> PagingData.from(shows.map { it.toTvShow() }) },
        )
    }

    private fun refreshStartWatching() {
        if (state.value.isRefreshLoading) return
        pagedShows.update { it.copy(isRefreshLoading = true) }
        coroutineScope.launch {
            syncStartWatchingInteractor(SyncStartWatchingInteractor.Param(forceRefresh = true)).onCompletion { cause ->
                if (cause != null) pagedShows.update { it.copy(isRefreshLoading = false) }
            }.collect { status ->
                if (status is InvokeError) {
                    logger.error(LOG_TAG, "Start Watching refresh failed", status.throwable)
                }
                pagedShows.update {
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
