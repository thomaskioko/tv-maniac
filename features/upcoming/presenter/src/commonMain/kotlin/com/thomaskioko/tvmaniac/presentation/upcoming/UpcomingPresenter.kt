package com.thomaskioko.tvmaniac.presentation.upcoming

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.domain.upcomingepisodes.ObserveUpcomingEpisodesInteractor
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.scope.ProgressChildScope
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@ChildPresenter(scope = ProgressChildScope::class, parentScope = ProgressRoot::class)
@Inject
public class UpcomingPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val stateMapper: UpcomingStateMapper,
    observeUpcomingEpisodesInteractor: ObserveUpcomingEpisodesInteractor,
) : ComponentContext by componentContext, ProgressPage {

    private val coroutineScope = coroutineScope()

    init {
        observeUpcomingEpisodesInteractor(Unit)
    }

    public val state: StateFlow<UpcomingState> = observeUpcomingEpisodesInteractor.flow
        .map { groups -> UpcomingState(isLoading = false, groups = stateMapper.toGroups(groups)) }
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = UpcomingState(),
        )

    public val stateValue: Value<UpcomingState> = state.asValue(coroutineScope)

    override val showLoadingIndicator: Flow<Boolean> = state.map { it.isLoading }

    public fun dispatch(action: UpcomingAction) {
        when (action) {
            is UpcomingShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
        }
    }
}
