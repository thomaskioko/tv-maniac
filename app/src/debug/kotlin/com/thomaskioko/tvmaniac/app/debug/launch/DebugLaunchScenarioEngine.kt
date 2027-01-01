package com.thomaskioko.tvmaniac.app.debug.launch

import com.thomaskioko.tvmaniac.launcharguments.LaunchScenarioEngine
import com.thomaskioko.tvmaniac.launcharguments.implementation.DefaultLaunchScenarioEngine
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.Scenarios
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, replaces = [DefaultLaunchScenarioEngine::class])
public class DebugLaunchScenarioEngine(
    private val storedScenario: StoredLaunchScenario,
) : LaunchScenarioEngine {

    private val registeredScenario: String? by lazy {
        storedScenario.name
            ?.takeIf(::isSupportedScenario)
            ?.also { Scenarios.apply(MockEngineHandler.handler, it) }
    }

    override fun engineOrNull(): HttpClientEngine? {
        registeredScenario ?: return null
        return MockEngine { request -> MockEngineHandler.handler.handle(this, request) }
    }
}
