package com.thomaskioko.tvmaniac.castlist.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreateSimple
import com.thomaskioko.tvmaniac.castlist.nav.CastListRoute
import com.thomaskioko.tvmaniac.castlist.presenter.model.CastListTab
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCrewInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.model.groupByDepartment
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

@NavDestination(
    route = CastListRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class CastListPresenter internal constructor(
    @Assisted private val showId: Long,
    componentContext: ComponentContext,
    observeCastInteractor: ObserveCastInteractor,
    observeCrewInteractor: ObserveCrewInteractor,
    observableShowDetailsInteractor: ObservableShowDetailsInteractor,
    private val navigator: Navigator,
    private val localizer: Localizer,
) {

    private val coroutineScope = componentContext.coroutineScope()
    private val query = componentContext.instanceKeeper.getOrCreateSimple(key = "query") { MutableStateFlow("") }
    private val selectedTab = componentContext.instanceKeeper.getOrCreateSimple(key = "selectedTab") {
        MutableStateFlow(CastListTab.Cast)
    }
    private val emptyLabel = localizer.getString(StringResourceKey.LabelCastSearchEmpty)
    private val labelsState = CastListState(
        title = localizer.getString(StringResourceKey.TitleCastAndCrew),
        castLabel = localizer.getString(StringResourceKey.TitleCasts),
        crewLabel = localizer.getString(StringResourceKey.LabelCrew),
        closeLabel = localizer.getString(StringResourceKey.CdDismiss),
        searchHint = localizer.getString(StringResourceKey.LabelCastSearchHint),
        clearLabel = localizer.getString(StringResourceKey.CdClearText),
    )

    public val state: StateFlow<CastListState> = combine(
        observableShowDetailsInteractor.flow.map { it.title }.onStart { emit("") },
        observeCastInteractor.flow,
        observeCrewInteractor.flow,
        query,
        selectedTab,
    ) { showTitle, cast, crew, text, tab ->
        val hasCast = cast.isNotEmpty()
        val hasCrew = crew.groupByDepartment().isNotEmpty()
        val shownTab = when {
            !hasCrew -> CastListTab.Cast
            !hasCast -> CastListTab.Crew
            else -> tab
        }
        val search = text.trim()
        val matchingCast = cast.matchingNameOrCharacter(search).toCastListCastModels(localizer)
        val matchingCrew = crew.matchingNameOrJob(search).toCastListDepartmentModels(localizer)
        val hasNoMatch = search.isNotEmpty() && when (shownTab) {
            CastListTab.Cast -> matchingCast.isEmpty()
            CastListTab.Crew -> matchingCrew.isEmpty()
        }
        labelsState.copy(
            showTitle = showTitle,
            query = text,
            selectedTab = shownTab,
            isShowingTabs = hasCast && hasCrew,
            cast = matchingCast,
            crew = matchingCrew,
            emptyLabel = emptyLabel.takeIf { hasNoMatch },
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = labelsState,
    )

    public val stateValue: Value<CastListState> = state.asValue(coroutineScope)

    init {
        observeCastInteractor(showId)
        observeCrewInteractor(showId)
        observableShowDetailsInteractor(showId)
    }

    public fun dispatch(action: CastListAction) {
        when (action) {
            is CastListAction.QueryChanged -> query.value = action.text
            is CastListAction.TabSelected -> selectedTab.value = action.tab
            is CastListAction.PersonClicked -> navigator.navigateTo(PersonSheetRoute(personId = action.id, showId = showId))
            CastListAction.Dismissed -> navigator.dismissOverlay()
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(showId: Long): CastListPresenter
    }
}
