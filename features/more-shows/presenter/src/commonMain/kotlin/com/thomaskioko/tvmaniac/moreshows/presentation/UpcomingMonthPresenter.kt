package com.thomaskioko.tvmaniac.moreshows.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingList
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsRepository
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.moreshows.nav.UpcomingMonthRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.api.formatDay
import com.thomaskioko.tvmaniac.util.api.formatMonth
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.StateFlow

@NavDestination(
    route = UpcomingMonthRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@AssistedInject
public class UpcomingMonthPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val isoMonth: String,
    private val navigator: Navigator,
    private val upcomingShowsRepository: UpcomingShowsRepository,
    private val localizer: Localizer,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    errorToStringMapper: ErrorToStringMapper,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val pagedShows = PagedShows(coroutineScope = coroutineScope, errorToStringMapper = errorToStringMapper)

    init {
        loadMonth(forceRefresh = false)
    }

    public val state: StateFlow<MoreShowsState> = pagedShows.state

    public val stateValue: Value<MoreShowsState> = state.asValue(coroutineScope)

    public fun dispatch(action: MoreShowsActions) {
        when (action) {
            is MoreShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            MoreBackClicked -> navigator.navigateBack()
            RefreshMoreShows -> loadMonth(forceRefresh = true)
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

    private fun loadMonth(forceRefresh: Boolean) {
        val languageTag = localizer.getString(StringResourceKey.LanguageTag)
        pagedShows.load(
            title = formatterUtil.formatMonth(isoMonth, today = dateTimeProvider.todayAsIsoDate(), languageTag = languageTag),
            pages = upcomingShowsRepository.getPagedUpcomingShows(list = UpcomingList.Month(isoMonth), forceRefresh = forceRefresh),
            isRefresh = forceRefresh,
            transform = { show ->
                show.toTvShow().copy(year = null, date = show.firstAirDate?.let { formatterUtil.formatDay(it, languageTag) })
            },
        )
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(isoMonth: String): UpcomingMonthPresenter
    }
}
