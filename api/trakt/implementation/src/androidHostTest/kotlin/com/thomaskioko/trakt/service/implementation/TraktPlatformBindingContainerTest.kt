package com.thomaskioko.trakt.service.implementation

import com.thomaskioko.tvmaniac.launcharguments.LaunchScenarioEngine
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.engine.okhttp.OkHttpEngine
import kotlin.test.Test

class TraktPlatformBindingContainerTest {

    @Test
    fun `should use the scenario engine given the launch scenario has one`() {
        val scenarioEngine = MockEngine { respondOk() }

        val engine = TraktPlatformBindingContainer.provideTraktHttpClientEngine(launchScenario(scenarioEngine))

        engine shouldBeSameInstanceAs scenarioEngine
    }

    @Test
    fun `should use OkHttp given the launch scenario has no engine`() {
        val engine = TraktPlatformBindingContainer.provideTraktHttpClientEngine(launchScenario(engine = null))

        engine.shouldBeInstanceOf<OkHttpEngine>()
    }

    private fun launchScenario(engine: HttpClientEngine?): LaunchScenarioEngine = object : LaunchScenarioEngine {
        override fun engineOrNull(): HttpClientEngine? = engine
    }
}
