package com.thomaskioko.tvmaniac.app.debug.launch

import com.thomaskioko.tvmaniac.app.launch.DefaultLaunchScenarioSwitcher
import com.thomaskioko.tvmaniac.app.launch.LaunchScenarioSwitcher
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

private const val NO_SCENARIO = "none"

@ContributesBinding(AppScope::class, replaces = [DefaultLaunchScenarioSwitcher::class])
public class DebugLaunchScenarioSwitcher(
    private val storedScenario: StoredLaunchScenario,
    private val logger: Logger,
) : LaunchScenarioSwitcher {

    override fun storeRequestedScenario(arguments: Map<String, String>): Map<String, String>? {
        val requested = arguments[LaunchArguments.STUB_SCENARIO] ?: return arguments
        val scenario = requested.takeUnless { it == NO_SCENARIO }
        val supported = scenario == null || isSupportedScenario(scenario)
        if (supported && scenario == storedScenario.name) return arguments
        if (supported && storedScenario.save(scenario)) return null
        logger.warning(LaunchArguments.LOG_TAG, "Launch arguments: ignored scenario $requested")
        return arguments - LaunchArguments.STUB_SCENARIO
    }
}
