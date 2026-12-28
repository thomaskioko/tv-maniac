package com.thomaskioko.tvmaniac.presenter.showdetails.cast

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.castlist.nav.CastListRoute
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.domain.showdetails.FetchCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCastInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveCrewInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.presenter.showdetails.model.CastTab
import com.thomaskioko.tvmaniac.presenter.showdetails.toCastModels
import com.thomaskioko.tvmaniac.presenter.showdetails.toCrewDepartmentModels
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.scope.ShowDetailsChildScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val CAST_ROW_LIMIT = 20

@ChildPresenter(scope = ShowDetailsChildScope::class, parentScope = ShowDetailsRoute::class)
@AssistedInject
public class ShowDetailsCastPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val showId: Long,
    @Assisted private val forceRefresh: Boolean,
    observeCastInteractor: ObserveCastInteractor,
    observeCrewInteractor: ObserveCrewInteractor,
    private val fetchCastInteractor: FetchCastInteractor,
    private val navigator: Navigator,
    private val datastoreRepository: DatastoreRepository,
    private val accountManager: AccountManager,
    private val localizer: Localizer,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val selectedTab = MutableStateFlow(CastTab.CAST)
    private val labelsState = ShowDetailsCastState(
        title = localizer.getString(StringResourceKey.TitleCastAndCrew),
        castLabel = localizer.getString(StringResourceKey.TitleCasts),
        crewLabel = localizer.getString(StringResourceKey.LabelCrew),
        listStyleLabel = localizer.getString(StringResourceKey.CdToggleListStyle),
        seeAllLabel = localizer.getString(StringResourceKey.BtnSeeAll),
    )

    init {
        observeCastInteractor(showId)
        observeCrewInteractor(showId)
        fetchCast(forceRefresh = forceRefresh)
        observeAuthState()
    }

    public val state: StateFlow<ShowDetailsCastState> = combine(
        loadingState.observable,
        observeCastInteractor.flow,
        observeCrewInteractor.flow,
        datastoreRepository.observeCastListStyle(),
        uiMessageManager.message,
    ) { isLoading, cast, crew, listStyle, message ->
        labelsState.copy(
            castsList = cast.take(CAST_ROW_LIMIT).toCastModels(localizer),
            crew = crew.toCrewDepartmentModels(localizer),
            isListStyle = listStyle == ListStyle.LIST,
            isRefreshing = isLoading,
            message = message,
        )
    }.combine(selectedTab) { state, tab ->
        state.copy(selectedTab = tab)
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = labelsState,
    )

    public val stateValue: Value<ShowDetailsCastState> = state.asValue(coroutineScope)

    public fun dispatch(action: ShowDetailsCastAction) {
        when (action) {
            is ShowDetailsCastTabSelected -> selectedTab.value = action.tab
            ShowDetailsCastListStyleToggled -> toggleListStyle()
            ShowDetailsCastSeeAllClicked -> navigator.navigateTo(CastListRoute(showId))
            is ShowDetailsCastPersonClicked -> navigator.navigateTo(PersonSheetRoute(personId = action.personId, showId = showId))
        }
    }

    public fun refresh() {
        fetchCast(forceRefresh = true)
    }

    public fun clearMessage(id: Long, shown: UiMessage?) {
        uiMessageManager.clearMessagesLike(id, shown)
    }

    private fun toggleListStyle() {
        coroutineScope.launch {
            val isListStyle = datastoreRepository.observeCastListStyle().first() == ListStyle.LIST
            datastoreRepository.saveCastListStyle(if (isListStyle) ListStyle.GRID else ListStyle.LIST)
        }
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .drop(1)
                .distinctUntilChanged()
                .filter { it }
                .collect { fetchCast(forceRefresh = true) }
        }
    }

    private fun fetchCast(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            fetchCastInteractor(FetchCastInteractor.Param(showId, forceRefresh))
                .collectStatus(
                    counter = loadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    sourceId = "Cast",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShowDetails,
                )
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(showId: Long, forceRefresh: Boolean): ShowDetailsCastPresenter
    }
}
