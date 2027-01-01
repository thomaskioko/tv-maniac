package com.thomaskioko.tvmaniac.app.debug.launch

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.Scenarios
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
internal class DebugLaunchScenarioEngineTest {

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val storedScenario = StoredLaunchScenario(application)

    @Test
    fun `should keep the app engines given no stored scenario`() {
        engine().engineOrNull().shouldBeNull()
    }

    @Test
    fun `should answer from the stub data given a stored scenario`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.name = Scenarios.SEARCH

        val response = engine().engineOrNull().shouldNotBeNull().search()

        response.status shouldBe HttpStatusCode.OK
        response.bodyAsText() shouldContain Scenarios.SEARCH_QUERY
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should register the scenario once given two clients`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.name = Scenarios.SEARCH
        val engine = engine()
        engine.engineOrNull().shouldNotBeNull()
        MockEngineHandler.handler.reset()

        val secondClient = engine.engineOrNull().shouldNotBeNull()

        runCatching { secondClient.search() }

        MockEngineHandler.handler.requestsBeforeStubs shouldHaveSize 1
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should keep the app engines given a stored scenario that needs a signed in account`() {
        storedScenario.name = Scenarios.AUTHENTICATED_TRAKT

        engine().engineOrNull().shouldBeNull()
    }

    @Test
    fun `should keep the app engines given a stored scenario that no longer exists`() {
        storedScenario.name = "removedScenario"

        engine().engineOrNull().shouldBeNull()
    }

    private fun engine() = DebugLaunchScenarioEngine(StoredLaunchScenario(application))

    private suspend fun HttpClientEngine.search(): HttpResponse =
        HttpClient(this).get("https://api.trakt.tv/search?type=show&query=Breaking%20Bad")
}
