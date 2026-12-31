package com.thomaskioko.tvmaniac.changelog.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.changelog.nav.ChangeLogRoute
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.domain.whatsnew.Change
import com.thomaskioko.tvmaniac.domain.whatsnew.ChangeLogInteractor
import com.thomaskioko.tvmaniac.domain.whatsnew.ChangeType
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@NavDestination(
    route = ChangeLogRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@Inject
public class ChangeLogPresenter internal constructor(
    componentContext: ComponentContext,
    private val changeLogInteractor: ChangeLogInteractor,
    private val dateTimeProvider: DateTimeProvider,
    private val navigator: Navigator,
    private val localizer: Localizer,
) {

    public val state: StateFlow<ChangeLogState> = MutableStateFlow(buildState()).asStateFlow()

    public val stateValue: Value<ChangeLogState> = state.asValue(componentContext.coroutineScope())

    public fun dispatch(action: ChangeLogAction) {
        when (action) {
            ChangeLogAction.BackClicked -> navigator.navigateBack()
        }
    }

    private fun buildState(): ChangeLogState = ChangeLogState(
        title = localizer.getString(StringResourceKey.LabelChangeLogTitle),
        backLabel = localizer.getString(StringResourceKey.CdBack),
        releases = changeLogInteractor.releases().mapIndexed { index, release ->
            ChangeLogRelease(
                version = release.version,
                date = dateTimeProvider.formatDisplayDate(release.date),
                latestLabel = if (index == 0) localizer.getString(StringResourceKey.LabelChangeLogLatest) else null,
                changes = release.changes.map(::buildEntry).toImmutableList(),
            )
        }.toImmutableList(),
    )

    private fun buildEntry(change: Change): ChangeLogEntry {
        val (kind, label) = when (change.type) {
            ChangeType.New -> ChangeLogKind.New to StringResourceKey.LabelChangeLogNew
            ChangeType.Improved -> ChangeLogKind.Improved to StringResourceKey.LabelChangeLogImproved
            ChangeType.Fixed -> ChangeLogKind.Fixed to StringResourceKey.LabelChangeLogFixed
        }
        return ChangeLogEntry(
            kind = kind,
            kindLabel = localizer.getString(label),
            title = change.title,
            subtitle = change.description,
        )
    }
}
