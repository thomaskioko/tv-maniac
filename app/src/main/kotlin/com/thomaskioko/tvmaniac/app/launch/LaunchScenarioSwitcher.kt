package com.thomaskioko.tvmaniac.app.launch

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

public interface LaunchScenarioSwitcher {
    public fun argumentsUnlessRestartNeeded(arguments: Map<String, String>): Map<String, String>?
}

@ContributesBinding(AppScope::class)
public class DefaultLaunchScenarioSwitcher : LaunchScenarioSwitcher {
    override fun argumentsUnlessRestartNeeded(arguments: Map<String, String>): Map<String, String> = arguments
}
