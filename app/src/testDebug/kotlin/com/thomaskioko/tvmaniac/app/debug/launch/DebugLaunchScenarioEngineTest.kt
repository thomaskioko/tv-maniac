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
    private val storedScenario get() = StoredLaunchScenario(application)

    @Test
    fun `should keep the app engines given no stored scenario`() {
        engine().engineOrNull().shouldBeNull()
    }

    @Test
    fun `should answer from the stub data given a stored scenario`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.save(Scenarios.SEARCH)

        val response = engine().engineOrNull().shouldNotBeNull().search()

        response.status shouldBe HttpStatusCode.OK
        response.bodyAsText() shouldContain Scenarios.SEARCH_QUERY
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should answer signed out with no search data given the unauthenticated scenario`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.save(Scenarios.UNAUTHENTICATED)

        val client = engine().engineOrNull().shouldNotBeNull()

        client.fetch("https://api.trakt.tv/users/me").status shouldBe HttpStatusCode.Unauthorized
        runCatching { client.search() }.exceptionOrNull().shouldNotBeNull().message shouldContain "No stub registered"
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should answer that the second season is missing given the unaired season scenario`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.save(Scenarios.UNAIRED_SEASON)

        val response = engine().engineOrNull().shouldNotBeNull().fetch("https://api.themoviedb.org/3/tv/1396/season/2")

        response.status shouldBe HttpStatusCode.NotFound
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should register the scenario once given two clients`() = runTest {
        MockEngineHandler.handler.reset()
        storedScenario.save(Scenarios.SEARCH)
        val engine = engine()
        engine.engineOrNull().shouldNotBeNull().search().status shouldBe HttpStatusCode.OK
        MockEngineHandler.handler.reset()

        val secondClient = engine.engineOrNull().shouldNotBeNull()

        runCatching { secondClient.search() }

        MockEngineHandler.handler.requestsBeforeStubs shouldHaveSize 1
        MockEngineHandler.handler.reset()
    }

    @Test
    fun `should keep the app engines given a stored scenario that needs a signed in account`() {
        storedScenario.save(Scenarios.AUTHENTICATED_TRAKT)

        engine().engineOrNull().shouldBeNull()
    }

    @Test
    fun `should keep the app engines given a stored scenario that no longer exists`() {
        storedScenario.save("removedScenario")

        engine().engineOrNull().shouldBeNull()
    }

    private fun engine() = DebugLaunchScenarioEngine(StoredLaunchScenario(application))

    private suspend fun HttpClientEngine.search(): HttpResponse =
        fetch("https://api.trakt.tv/search?type=show&query=Breaking%20Bad")

    private suspend fun HttpClientEngine.fetch(url: String): HttpResponse = HttpClient(this).get(url)
}
