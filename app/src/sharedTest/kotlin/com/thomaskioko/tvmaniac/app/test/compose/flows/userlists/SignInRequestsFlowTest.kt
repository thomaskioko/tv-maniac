package com.thomaskioko.tvmaniac.app.test.compose.flows.userlists

import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testing.integration.Endpoint
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.TEST_PROFILE_SLUG
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

internal class SignInRequestsFlowTest : BaseAppFlowTest() {

    @Test
    fun givenSignedOutUser_whenSignsIn_thenProfileAndListsAreRequestedOnce() = runAppFlowTest {
        val requestedPaths = mutableListOf<String>()
        scenarios.stubUnauthenticatedState()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot.clickProfileTab()
        profileRobot.assertSignInButtonDisplayed()
        countRequestsOnSignIn(requestedPaths)

        profileRobot.clickSignInButton()
        rootRobot.dismissNotificationRationale()
        profileRobot.assertUserCardDisplayed(slug = TEST_PROFILE_SLUG)
        composeUi.waitForIdle()

        assertEquals(mapOf(PROFILE.path to 1, LISTS.path to 1), requestedPaths.groupingBy { it }.eachCount())
    }

    private fun AppFlowScope.countRequestsOnSignIn(requestedPaths: MutableList<String>) {
        scenarios.stubAuthenticatedSyncOnSignIn {
            listOf(PROFILE, LISTS).forEach { endpoint -> countRequests(endpoint, requestedPaths) }
        }
    }

    private fun countRequests(endpoint: Endpoint.Exact, requestedPaths: MutableList<String>) {
        val handler = MockEngineHandler.handler
        handler.stub(path = endpoint.path, host = endpoint.host) {
            requestedPaths += endpoint.path
            delay(RESPONSE_DELAY)
            respond(content = FixtureLoader.load(endpoint.successFixture), headers = handler.jsonHeaders)
        }
    }

    private companion object {
        private val RESPONSE_DELAY = 1.seconds
        private val PROFILE = Endpoints.Trakt.UsersMe
        private val LISTS = Endpoints.Trakt.userLists(TEST_PROFILE_SLUG)
    }
}
