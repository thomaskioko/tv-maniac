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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    subscriptionManager: SubscriptionManager,
    continueWatchingPageFactory: ContinueWatchingPageFactory,
    startWatchingPageFactory: StartWatchingPageFactory,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val continueWatchingTitle = localizer.getString(StringResourceKey.LabelContinueWatching)
    private val startWatchingTitle = localizer.getString(StringResourceKey.LabelStartWatching)

    private val selectedPage = MutableStateFlow(0)
    private val query = MutableStateFlow("")
    private val searchActive = MutableStateFlow(false)

    public val continueWatching: MyShowsPage =
        continueWatchingPageFactory.create(childContext(key = "ContinueWatching"))

    public val startWatching: MyShowsPage =
        startWatchingPageFactory.create(childContext(key = "StartWatching"))

    public val state: StateFlow<MyShowsState> = combine(
        selectedPage,
        query,
        searchActive,
        repository.observeListStyle(),
        repository.observeSortOption(),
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
            listStyle = (if (hasListViewTypesAccess) listStyle else listStyle.freeFallback).toPresenter(),
            isListStyleLocked = !hasListViewTypesAccess,
            sortOption = sortOption.toPresenter(),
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
        if (listStyle.isPremium && state.value.isListStyleLocked) return
        coroutineScope.launch {
            repository.saveListStyle(listStyle)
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
