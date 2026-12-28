package com.thomaskioko.tvmaniac.personsheet.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.people.FetchPersonInteractor
import com.thomaskioko.tvmaniac.domain.people.ObservePersonInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetParam
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@NavDestination(
    route = PersonSheetRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class PersonSheetPresenter internal constructor(
    @Assisted private val param: PersonSheetParam,
    componentContext: ComponentContext,
    observePersonInteractor: ObservePersonInteractor,
    private val fetchPersonInteractor: FetchPersonInteractor,
    private val navigator: Navigator,
    private val localizer: Localizer,
    private val dateTimeProvider: DateTimeProvider,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) {

    private val coroutineScope = componentContext.coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val labelsState = PersonSheetState(
        otherShowsTitle = localizer.getString(StringResourceKey.LabelPersonOtherShows),
        closeLabel = localizer.getString(StringResourceKey.CdDismiss),
        showMoreLabel = localizer.getString(StringResourceKey.LabelLibraryFilterShowMore),
        showLessLabel = localizer.getString(StringResourceKey.LabelLibraryFilterShowLess),
    )

    public val state: StateFlow<PersonSheetState> = combine(
        loadingState.observable,
        observePersonInteractor.flow,
        uiMessageManager.message,
    ) { isFetching, person, message ->
        val personState = person?.let { labelsState.withPerson(it, param.showId, localizer, dateTimeProvider) } ?: labelsState
        personState.copy(
            isLoading = person == null && isFetching,
            message = message,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = labelsState,
    )

    public val stateValue: Value<PersonSheetState> = state.asValue(coroutineScope)

    init {
        observePersonInteractor(ObservePersonInteractor.Param(personId = param.personId, showId = param.showId))
        fetchPerson()
    }

    public fun dispatch(action: PersonSheetAction) {
        when (action) {
            is PersonSheetAction.ShowClicked -> openShow(action.showTmdbId)
            is PersonSheetAction.MessageShown -> clearMessage(action.id)
            PersonSheetAction.Dismissed -> navigator.dismissOverlay()
        }
    }

    private fun openShow(showTmdbId: Long) {
        navigator.dismissOverlay()
        navigator.pushToFront(ShowDetailsRoute(ShowDetailsParam(showId = showTmdbId)))
    }

    private fun fetchPerson() {
        coroutineScope.launch {
            fetchPersonInteractor(FetchPersonInteractor.Param(param.personId))
                .collectStatus(
                    counter = loadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                )
        }
    }

    private fun clearMessage(id: Long) {
        coroutineScope.launch {
            uiMessageManager.clearMessage(id)
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: PersonSheetParam): PersonSheetPresenter
    }
}
