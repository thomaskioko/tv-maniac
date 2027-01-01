package com.thomaskioko.tvmaniac.app.di

import androidx.activity.ComponentActivity
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.defaultComponentContext
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.TvManicApplication
import com.thomaskioko.tvmaniac.app.launch.LaunchScenarioSwitcher
import com.thomaskioko.tvmaniac.app.ui.di.AppRootProvider
import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.launcharguments.LaunchArgumentsApplier
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.NavRouteBinding
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.ui.ScreenContent
import com.thomaskioko.tvmaniac.navigation.ui.SheetContent
import com.thomaskioko.tvmaniac.presenter.root.RootPresenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.asContribution
import kotlinx.coroutines.CoroutineScope

@GraphExtension(ActivityScope::class)
@SingleIn(ActivityScope::class)
public interface ActivityGraph : AppRootProvider {
    public val authManagers: Map<SyncProviderSource, AuthManager>
    override val rootPresenter: RootPresenter
    public val navigator: Navigator
    override val screenContents: Set<ScreenContent>
    override val sheetContents: Set<SheetContent>
    public val navDestinations: Set<NavDestination<*>>
    public val navRouteBindings: Set<NavRouteBinding<*>>
    public val debugConfig: DebugConfig
    public val launchScenarioSwitcher: LaunchScenarioSwitcher
    public val launchArgumentsApplier: LaunchArgumentsApplier

    @IoCoroutineScope
    public val ioScope: CoroutineScope

    @Provides
    public fun provideComponentContext(
        activity: ComponentActivity,
    ): ComponentContext = activity.defaultComponentContext()

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    public interface Factory {
        public fun createGraph(
            @Provides activity: ComponentActivity,
        ): ActivityGraph
    }

    public companion object {
        public fun create(activity: ComponentActivity): ActivityGraph =
            (activity.application as TvManicApplication)
                .getApplicationGraph()
                .asContribution<Factory>()
                .createGraph(activity)
    }
}
