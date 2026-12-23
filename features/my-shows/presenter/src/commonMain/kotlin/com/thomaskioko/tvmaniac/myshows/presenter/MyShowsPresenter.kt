package com.thomaskioko.tvmaniac.myshows.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.myshows.nav.ContinueWatchingPageFactory
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsPage
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import com.thomaskioko.tvmaniac.myshows.nav.StartWatchingPageFactory
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import com.thomaskioko.tvmaniac.watchlistprefs.api.WatchlistPrefsRepository
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject
@NavDestination(
    route = MyShowsRoot::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.TAB_ROOT,
)
public class MyShowsPresenter internal constructor(
    componentContext: ComponentContext,
    localizer: Localizer,
    private val repository: WatchlistPrefsRepository,
    private val subscriptionManager: SubscriptionManager,
    continueWatchingPageFactory: ContinueWatchingPageFactory,
    startWatchingPageFactory: StartWatchingPageFactory,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val continueWatchingTitle = localizer.getString(StringResourceKey.LabelContinueWatching)
    private val startWatchingTitle = localizer.getString(StringResourceKey.LabelStartWatching)

    private val selectedPage = MutableStateFlow(0)
    private val query = MutableStateFlow("")
    private val searchActive = MutableStateFlow(false)
    private var premiumListStyleJob: Job? = null

    public val continueWatching: MyShowsPage =
        continueWatchingPageFactory.create(childContext(key = "ContinueWatching"))

    public val startWatching: MyShowsPage =
        startWatchingPageFactory.create(childContext(key = "StartWatching"))

    private val resolvedListStyle = kotlinx.coroutines.flow.combine(
        repository.observeListStyle(),
        subscriptionManager.observeAccess(SubscriptionFeature.ListViewTypes),
    ) { listStyle, hasAccess ->
        if (hasAccess) listStyle else listStyle.freeFallback
    }.map { it.toPresenter() }

    private val sortOption = repository.observeSortOption().map { it.toPresenter() }

    public val state: StateFlow<MyShowsState> = combine(
        selectedPage,
        query,
        searchActive,
        resolvedListStyle,
        sortOption,
        continueWatching.showRefreshIndicator,
        startWatching.showRefreshIndicator,
        subscriptionManager.observeAccess(SubscriptionFeature.ListViewTypes),
    ) { page, currentQuery, isSearchActive, listStyle, sortOption, continueWatchingRefreshing, startWatchingRefreshing,
        hasListViewTypesAccess,
        ->
        MyShowsState(
            selectedPage = page,
            continueWatchingTitle = continueWatchingTitle,
            startWatchingTitle = startWatchingTitle,
            query = currentQuery,
            isSearchActive = isSearchActive,
            listStyle = listStyle,
            isListStyleLocked = !hasListViewTypesAccess,
            sortOption = sortOption,
            showRefreshIndicator = if (page == 0) continueWatchingRefreshing else startWatchingRefreshing,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = MyShowsState(
            continueWatchingTitle = continueWatchingTitle,
            startWatchingTitle = startWatchingTitle,
        ),
    )

    public val stateValue: Value<MyShowsState> = state.asValue(coroutineScope)

    public fun dispatch(action: MyShowsAction) {
        when (action) {
            is MyShowsAction.SelectPage -> selectedPage.value = action.index
            is MyShowsAction.QueryChanged -> updateQuery(action.query)
            is MyShowsAction.ClearQuery -> updateQuery("")
            is MyShowsAction.ToggleSearch -> toggleSearch()
            is MyShowsAction.ChangeListStyle -> changeListStyle(action.listStyle.toData())
            is MyShowsAction.UpgradeClicked -> Unit
            is MyShowsAction.ChangeSortOption -> coroutineScope.launch {
                repository.saveSortOption(action.sortOption.toData())
            }
        }
    }

    private fun changeListStyle(listStyle: ListStyle) {
        premiumListStyleJob?.cancel()
        if (!listStyle.isPremium) {
            coroutineScope.launch { repository.saveListStyle(listStyle) }
            return
        }
        premiumListStyleJob = coroutineScope.launch {
            if (subscriptionManager.hasAccess(SubscriptionFeature.ListViewTypes)) repository.saveListStyle(listStyle)
        }
    }

    private fun updateQuery(value: String) {
        query.value = value
        continueWatching.onQueryChanged(value)
        startWatching.onQueryChanged(value)
    }

    private fun toggleSearch() {
        val nowActive = !searchActive.value
        searchActive.value = nowActive
        if (!nowActive) {
            updateQuery("")
        }
    }
}
