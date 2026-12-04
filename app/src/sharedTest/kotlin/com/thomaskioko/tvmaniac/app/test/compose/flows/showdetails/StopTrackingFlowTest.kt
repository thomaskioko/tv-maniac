package com.thomaskioko.tvmaniac.app.test.compose.flows.showdetails

import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.app.test.compose.stubs.stubRecorded
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.TEST_NEXT_WEEK
import com.thomaskioko.tvmaniac.testing.integration.stubEndpointFixture
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

@OptIn(ExperimentalTestApi::class)
internal class StopTrackingFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val forAllMankindTmdbId = 87917L
    private val testUnstartedShowTmdbId = 555555L
    private val pilotEpisodeTraktId = 73640L
    private val secondEpisodeTraktId = 73641L
    private val requestsTimeoutMillis = 15_000L

    private val watchlistWithoutBreakingBad = "trakt/users/watchlist/without_breaking_bad.json"
    private val watchedWithoutBreakingBad = "trakt/sync/watched/shows/without_breaking_bad.json"
    private val watchedWithTwoBreakingBadEpisodes = "trakt/sync/watched/shows/breaking_bad_two_episodes.json"
    private val upNextWithoutBreakingBad = "trakt/sync/progress/up_next_nitro/without_breaking_bad.json"
    private val watchedWithTestUnstartedShow = "trakt/sync/watched/shows/with_test_unstarted_show.json"
    private val watchedWithTwoBreakingBadEpisodesAndTestUnstartedShow =
        "trakt/sync/watched/shows/breaking_bad_two_episodes_with_test_unstarted_show.json"
    private val droppedWithBreakingBad = "trakt/users/hidden/dropped/breaking_bad.json"

    private val droppedRequests = listOf("POST /users/hidden/dropped", "POST /users/hidden/calendar")

    @Test
    fun givenWatchedShowNotOnWatchlist_whenStopTrackingClicked_thenShowStaysOutOfContinueWatching() = runAppFlowTest {
        val sentRequests = CopyOnWriteArrayList<String>()
        scenarios.stubAuthenticatedSync()
        MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.UsersMeWatchlistShows, watchlistWithoutBreakingBad)
        stubRecordedPosts(sentRequests)
        MockEngineHandler.handler.stubRecorded(Endpoints.Trakt.SyncWatchedShows, sentRequests)

        rootRobot.dismissNotificationRationale()

        discoverRobot.assertDiscoverScreenDisplayed()

        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot
            .scrollToShowCard(breakingBadTmdbId)
            .assertShowCardDisplayed(breakingBadTmdbId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertStopTrackingButtonDisplayed()
            .clickStopTrackingButton()
            .assertTrackButtonDisplayed()
            .clickBackButton()

        composeUi.waitUntil(timeoutMillis = requestsTimeoutMillis) { sentRequests.posts().size == droppedRequests.size }

        watchlistRobot
            .assertMyShowsScreenDisplayed()
            .assertShowCardDoesNotExist(breakingBadTmdbId)
            .assertShowCardDisplayed(forAllMankindTmdbId)

        MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.UsersHiddenDropped, droppedWithBreakingBad)
        pullToRefreshAndWaitForRefreshedShow(sentRequests, watchedWithTestUnstartedShow)

        watchlistRobot
            .assertShowCardDoesNotExist(breakingBadTmdbId)
            .assertShowCardDisplayed(forAllMankindTmdbId)

        sentRequests.posts() shouldContainExactlyInAnyOrder droppedRequests
    }

    @Test
    fun givenTrackedShowWithTwoWatchedEpisodes_whenStopTrackingClicked_thenShowDetailsKeepsProgressAfterRefresh() =
        runAppFlowTest {
            val sentRequests = CopyOnWriteArrayList<String>()
            scenarios.stubPublicCatalog()
            scenarios.stubActiveProvider(SyncProviderSource.TRAKT) {
                MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.UsersMeWatchlistShows, watchlistWithoutBreakingBad)
                MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.SyncWatchedShows, watchedWithoutBreakingBad)
                MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.SyncProgressUpNextNitro, upNextWithoutBreakingBad)
                scenarios.calendar.stubEmptyWeek()
                scenarios.calendar.stubEmptyWeek(weekStart = TEST_NEXT_WEEK)
            }
            stubRecordedPosts(sentRequests)
            MockEngineHandler.handler.stubRecorded(
                endpoint = Endpoints.Trakt.SyncWatchedShows,
                sentRequests = sentRequests,
                fixturePath = watchedWithoutBreakingBad,
            )

            rootRobot.dismissNotificationRationale()

            discoverRobot
                .assertFeaturedPagerDisplayed()
                .clickShowCard(breakingBadTmdbId)

            trackShow()

            showDetailsRobot
                .clickSeasonChip(seasonNumber = 1L)
                .clickMarkWatched(pilotEpisodeTraktId)
                .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
                .clickMarkWatched(secondEpisodeTraktId)
                .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
                .clickBackButton()

            showDetailsRobot
                .assertShowDetailsDisplayed()
                .clickStopTrackingButton()
                .assertTrackButtonDisplayed()
                .assertEpisodesWatchedCount(watchedCount = 2)

            composeUi.waitUntil(timeoutMillis = requestsTimeoutMillis) {
                sentRequests.posts().containsAll(droppedRequests)
            }

            MockEngineHandler.handler.stubEndpointFixture(Endpoints.Trakt.UsersHiddenDropped, droppedWithBreakingBad)
            MockEngineHandler.handler.stubRecorded(
                endpoint = Endpoints.Trakt.SyncWatchedShows,
                sentRequests = sentRequests,
                fixturePath = watchedWithTwoBreakingBadEpisodes,
            )

            showDetailsRobot.clickBackButton()

            homeRobot
                .clickMyShowsTab()
                .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

            pullToRefreshAndWaitForRefreshedShow(sentRequests, watchedWithTwoBreakingBadEpisodesAndTestUnstartedShow)

            watchlistRobot
                .assertShowCardDoesNotExist(breakingBadTmdbId)
                .assertShowCardDisplayed(forAllMankindTmdbId)

            homeRobot.clickDiscoverTab()

            discoverRobot
                .assertDiscoverScreenDisplayed()
                .clickShowCard(breakingBadTmdbId)

            showDetailsRobot
                .assertShowDetailsDisplayed()
                .assertTrackButtonDisplayed()
                .assertEpisodesWatchedCount(watchedCount = 2)
                .clickSeasonChip(seasonNumber = 1L)

            seasonDetailsRobot
                .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
                .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)

            sentRequests.posts().count { it == "POST /sync/watchlist" } shouldBe 1
        }

    private fun stubRecordedPosts(sentRequests: MutableList<String>) {
        listOf(
            Endpoints.Trakt.SyncWatchlistAdd,
            Endpoints.Trakt.SyncWatchlistRemove,
            Endpoints.Trakt.UsersHiddenDroppedAdd,
            Endpoints.Trakt.UsersHiddenCalendarAdd,
        ).forEach { MockEngineHandler.handler.stubRecorded(it, sentRequests) }
    }

    private fun AppFlowScope.pullToRefreshAndWaitForRefreshedShow(
        sentRequests: MutableList<String>,
        refreshedWatchedShows: String,
    ) {
        watchlistRobot.assertShowCardDoesNotExist(testUnstartedShowTmdbId)
        MockEngineHandler.handler.stubRecorded(
            endpoint = Endpoints.Trakt.SyncWatchedShows,
            sentRequests = sentRequests,
            fixturePath = refreshedWatchedShows,
        )
        val watchedShowsRequestsBefore = sentRequests.count { it == "GET /sync/watched/shows" }
        watchlistRobot.pullToRefresh()
        composeUi.waitUntil(timeoutMillis = requestsTimeoutMillis) {
            sentRequests.count { it == "GET /sync/watched/shows" } > watchedShowsRequestsBefore
        }
        watchlistRobot
            .scrollToShowCard(testUnstartedShowTmdbId)
            .assertShowCardDisplayed(testUnstartedShowTmdbId)
    }

    private fun List<String>.posts(): List<String> = filter { it.startsWith("POST") }
}
