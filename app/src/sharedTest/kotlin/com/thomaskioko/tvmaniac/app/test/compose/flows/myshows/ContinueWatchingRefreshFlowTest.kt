package com.thomaskioko.tvmaniac.app.test.compose.flows.myshows

import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.app.test.compose.stubs.stubRecorded
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

@OptIn(ExperimentalTestApi::class)
internal class ContinueWatchingRefreshFlowTest : BaseAppFlowTest() {

    private val testUnstartedShowTmdbId = 555555L
    private val requestsTimeoutMillis = 15_000L
    private val watchedShowsRequest = "GET /sync/watched/shows"
    private val watchedWithTestUnstartedShow =
        "trakt/sync/watched/shows/breaking_bad_two_episodes_with_test_unstarted_show.json"

    @Test
    fun givenTraktAccountAtStartUp_whenContinueWatchingPulledToRefresh_thenRefreshedShowsAreDisplayed() = runAppFlowTest {
        val sentRequests = CopyOnWriteArrayList<String>()
        scenarios.stubAuthenticatedSync()

        rootRobot.dismissNotificationRationale()

        discoverRobot.assertDiscoverScreenDisplayed()

        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot.assertShowCardDoesNotExist(testUnstartedShowTmdbId)

        MockEngineHandler.handler.stubRecorded(
            endpoint = Endpoints.Trakt.SyncWatchedShows,
            sentRequests = sentRequests,
            fixturePath = watchedWithTestUnstartedShow,
        )

        watchlistRobot.pullToRefresh()

        composeUi.waitUntil(timeoutMillis = requestsTimeoutMillis) { sentRequests.contains(watchedShowsRequest) }

        watchlistRobot
            .scrollToShowCard(testUnstartedShowTmdbId)
            .assertShowCardDisplayed(testUnstartedShowTmdbId)
    }
}
