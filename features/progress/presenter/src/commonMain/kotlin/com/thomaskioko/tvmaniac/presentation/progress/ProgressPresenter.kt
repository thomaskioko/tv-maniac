package com.thomaskioko.tvmaniac.presentation.progress

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.progress.nav.CalendarPageFactory
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.UpNextPageFactory
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@Inject
@NavDestination(
    route = ProgressRoot::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.TAB_ROOT,
)
public class ProgressPresenter internal constructor(
    componentContext: ComponentContext,
    upNextPageFactory: UpNextPageFactory,
    calendarPageFactory: CalendarPageFactory,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val _state = MutableStateFlow(ProgressState())

    public val upNext: ProgressPage = upNextPageFactory.create(childContext(key = "UpNext"))

    public val calendar: ProgressPage = calendarPageFactory.create(childContext(key = "Calendar"))

    public val state: StateFlow<ProgressState> = combine(
        _state,
        upNext.showLoadingIndicator,
        calendar.showLoadingIndicator,
    ) { progressState, upNextLoading, calendarLoading ->
        progressState.copy(isLoading = upNextLoading || calendarLoading)
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = ProgressState(),
    )

    public val stateValue: Value<ProgressState> = state.asValue(coroutineScope)

    public fun dispatch(action: ProgressAction) {
        when (action) {
            is ProgressAction.SelectPage -> {
                _state.update { it.copy(selectedPage = action.index) }
            }
        }
    }
}
