package com.thomaskioko.tvmaniac.launcharguments.implementation

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.core.base.Initializer
import com.thomaskioko.tvmaniac.core.base.Initializers
import com.thomaskioko.tvmaniac.core.base.IoCoroutineScope
import com.thomaskioko.tvmaniac.launcharguments.LaunchArgumentsApplier
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import platform.Foundation.NSProcessInfo

@BindingContainer
@ContributesTo(AppScope::class)
public object IosLaunchArgumentsBindingContainer {

    @Provides
    @IntoSet
    @Initializers
    public fun provideLaunchArgumentsInitializer(
        applier: LaunchArgumentsApplier,
        debugConfig: DebugConfig,
        @IoCoroutineScope scope: CoroutineScope,
    ): Initializer = Initializer {
        if (debugConfig.isDebug) {
            val environment = NSProcessInfo.processInfo.environment.entries
                .associate { (name, value) -> name.toString() to value.toString() }
            scope.launch { applier.apply(environment) }
        }
    }
}
