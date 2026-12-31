package com.thomaskioko.tvmaniac.whatsnew.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.domain.whatsnew.WhatsNewInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.whatsnew.nav.WhatsNewRoute
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

private const val LOG_TAG = "WhatsNewPresenter"

@NavDestination(
    route = WhatsNewRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class WhatsNewPresenter internal constructor(
    @Assisted unseenOnly: Boolean,
    componentContext: ComponentContext,
    private val whatsNewInteractor: WhatsNewInteractor,
    private val navigator: Navigator,
    private val appScopeLauncher: AppScopeLauncher,
    localizer: Localizer,
    appMetadata: AppMetadata,
) {

    private val coroutineScope = componentContext.coroutineScope()
    private val labelsState = WhatsNewState(
        title = localizer.getString(StringResourceKey.LabelWhatsNewTitle),
        version = localizer.getString(StringResourceKey.SettingsAboutVersion, appMetadata.versionName),
        continueLabel = localizer.getString(StringResourceKey.ButtonWhatsNewContinue),
        settingsHint = localizer.getString(
            StringResourceKey.LabelWhatsNewSettingsHint,
            localizer.getString(StringResourceKey.LabelSettingsTitle),
            localizer.getString(StringResourceKey.LabelSettingsSectionBehavior),
        ),
        closeLabel = localizer.getString(StringResourceKey.CdDismiss),
    )

    public val state: StateFlow<WhatsNewState> = flow {
        val highlights = whatsNewInteractor.highlights(unseenOnly)
            .map { WhatsNewHighlight(title = it.title, subtitle = it.description) }
            .toImmutableList()
        emit(labelsState.copy(highlights = highlights))
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = labelsState,
    )

    public val stateValue: Value<WhatsNewState> = state.asValue(coroutineScope)

    public fun dispatch(action: WhatsNewAction) {
        when (action) {
            WhatsNewAction.Dismissed -> dismiss()
        }
    }

    private fun dismiss() {
        appScopeLauncher.launch(LOG_TAG) { whatsNewInteractor.markSeen() }
        navigator.dismissOverlay()
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(unseenOnly: Boolean): WhatsNewPresenter
    }
}
