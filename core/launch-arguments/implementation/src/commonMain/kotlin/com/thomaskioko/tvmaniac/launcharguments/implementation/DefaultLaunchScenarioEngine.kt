package com.thomaskioko.tvmaniac.launcharguments.implementation

import com.thomaskioko.tvmaniac.launcharguments.LaunchScenarioEngine
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.client.engine.HttpClientEngine

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultLaunchScenarioEngine : LaunchScenarioEngine {

    override fun engineOrNull(): HttpClientEngine? = null
}
