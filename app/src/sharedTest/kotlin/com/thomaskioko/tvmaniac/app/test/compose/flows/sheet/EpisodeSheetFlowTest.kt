package com.thomaskioko.tvmaniac.app.test.compose.flows.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.ScreenSource
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeSheetActionItem
import com.thomaskioko.tvmaniac.testing.integration.Endpoint
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.stubEndpoint
import com.thomaskioko.tvmaniac.testing.integration.util.FixtureLoader
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import io.kotest.matchers.shouldBe
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import org.junit.Test

internal class EpisodeSheetFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val pilotEpisodeTraktId = 73640L
    private val secondEpisodeTraktId = 73641L
    private val pilotSeasonNumber = 1L
    private val ratedScoreValue = 8
    private val droppedRequestsTimeoutMillis = 15_000L

    @Test
    fun givenAuthenticatedUser_whenUpNextCardClicked_thenOpensTheEpisodeScreen() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        openDiscoverWithUpNextCard()

        discoverRobot
            .clickUpNextCard(breakingBadTmdbId)
            .assertEpisodeDetailsDisplayed()
    }

    @Test
    fun givenEpisodeSheet_whenOpened_thenShowsAllActionItems() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        openEpisodeSheetFromDiscover()

        episodeSheetRobot
            .assertActionItemDisplayed(EpisodeSheetActionItem.MARK_WATCHED)
            .assertActionItemDisplayed(EpisodeSheetActionItem.OPEN_SHOW)
            .assertActionItemDisplayed(EpisodeSheetActionItem.OPEN_SEASON)
            .assertActionItemDisplayed(EpisodeSheetActionItem.UNFOLLOW)
    }

    @Test
    fun givenEpisodeSheet_whenOpenShowClicked_thenNavigatesToShowDetails() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        openEpisodeSheetFromDiscover()

        episodeSheetRobot
            .clickActionItem(EpisodeSheetActionItem.OPEN_SHOW)

        showDetailsRobot
            .assertStopTrackingButtonDisplayed()
    }

    @Test
    fun givenEpisodeSheet_whenOpenSeasonClicked_thenNavigatesToSeasonDetails() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        openEpisodeSheetFromDiscover()

        episodeSheetRobot
            .clickActionItem(EpisodeSheetActionItem.OPEN_SEASON)

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .scrollToEpisodeRow(pilotEpisodeTraktId)
            .assertEpisodeRowDisplayed(pilotEpisodeTraktId)
    }

    @Test
    fun givenEpisodeSheet_whenMarkWatchedClicked_thenMarksEpisodeWatched() = runAppFlowTest {
        scenarios.settings.enableCustomWatchDate()
        scenarios.stubAuthenticatedSync()

        openEpisodeSheetFromDiscover()

        episodeSheetRobot
            .clickActionItem(EpisodeSheetActionItem.MARK_WATCHED)

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        homeRobot.clickMyShowsTab()
        watchlistRobot.clickShowCard(breakingBadTmdbId)
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickSeasonChip(seasonNumber = pilotSeasonNumber)
        seasonDetailsRobot.assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
    }

    @Test
    fun givenWatchedEpisode_whenMarkedWatchedAgain_thenSheetShowsPlayCount() = runAppFlowTest {
        scenarios.settings.enableCustomWatchDate()
        scenarios.stubAuthenticatedSync()

        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()

        openSeasonDetails()

        openEpisodeSheet(episodeId = pilotEpisodeTraktId, source = ScreenSource.SEASON_DETAILS)

        episodeSheetRobot
            .assertPlayCountDoesNotExist()
            .clickActionItem(EpisodeSheetActionItem.MARK_WATCHED)

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()

        openEpisodeSheet(episodeId = pilotEpisodeTraktId, source = ScreenSource.SEASON_DETAILS)

        episodeSheetRobot
            .assertPlayCountDisplayed(count = 2)
    }

    @Test
    fun givenEpisodeSheet_whenEpisodeRated_thenRatingPersistsAndCanBeCleared() = runAppFlowTest {
        scenarios.stubTmdb()
        scenarios.stubActiveProvider(SyncProviderSource.TRAKT)

        openEpisodeSheetFromDiscover()

        episodeSheetRobot
            .clickRateAction()

        ratingSheetRobot
            .assertSheetDisplayed()
            .assertClearRatingButtonDoesNotExist()
            .clickScore(ratedScoreValue)
            .assertClearRatingButtonDisplayed()
            .clickClearRatingButton()
            .assertClearRatingButtonDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun givenTraktUser_whenStartedShowUnfollowedFromEpisodeSheet_thenSendsDroppedRequestsAndHidesShowFromUpNext() =
        runAppFlowTest {
            val sentPaths = mutableListOf<String>()
            stubRecordedPost(Endpoints.Trakt.UsersHiddenDroppedAdd, sentPaths)
            stubRecordedPost(Endpoints.Trakt.UsersHiddenCalendarAdd, sentPaths)
            MockEngineHandler.handler.stubEndpoint(Endpoints.Trakt.SyncWatchlistRemove, method = HttpMethod.Post)
            scenarios.stubAuthenticatedSync()

            openEpisodeSheetFromDiscover()

            episodeSheetRobot
                .clickActionItem(EpisodeSheetActionItem.UNFOLLOW)
            composeUi.waitUntil(timeoutMillis = droppedRequestsTimeoutMillis) { sentPaths.size == 2 }

            homeRobot
                .clickProgressTab()
                .assertTabSelected(HomeTestTags.PROGRESS_TAB)

            progressRobot
                .assertUpNextTabSelected()
                .assertUpNextPageDisplayed()
                .assertUpNextEpisodeDoesNotExist(breakingBadTmdbId)

            sentPaths shouldBe listOf("/users/hidden/dropped", "/users/hidden/calendar")
        }

    private fun stubRecordedPost(endpoint: Endpoint.Exact, sentPaths: MutableList<String>) {
        MockEngineHandler.handler.stub(method = endpoint.method, path = endpoint.path, host = endpoint.host) { request ->
            sentPaths += request.url.encodedPath
            respond(
                content = FixtureLoader.load(endpoint.successFixture),
                status = HttpStatusCode.OK,
                headers = MockEngineHandler.handler.jsonHeaders,
            )
        }
    }

    private fun AppFlowScope.openSeasonDetails() {
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot
            .scrollToShowCard(breakingBadTmdbId)
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickSeasonChip(seasonNumber = pilotSeasonNumber)

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertEpisodeRowDisplayed(pilotEpisodeTraktId)
    }

    private fun AppFlowScope.openDiscoverWithUpNextCard() {
        rootRobot.dismissNotificationRationale()

        discoverRobot.assertDiscoverScreenDisplayed()

        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot
            .scrollToShowCard(breakingBadTmdbId)
            .assertShowCardDisplayed(breakingBadTmdbId)

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .assertUpNextTabSelected()
            .assertUpNextPageDisplayed()
            .assertUpNextEpisodeDisplayed(breakingBadTmdbId)

        homeRobot
            .clickDiscoverTab()
            .assertTabSelected(HomeTestTags.DISCOVER_TAB)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardDisplayed(breakingBadTmdbId)
    }

    private fun AppFlowScope.openEpisodeSheetFromDiscover() {
        openDiscoverWithUpNextCard()

        openEpisodeSheet(episodeId = secondEpisodeTraktId, source = ScreenSource.DISCOVER)
    }

    private fun AppFlowScope.openEpisodeSheet(episodeId: Long, source: ScreenSource) {
        composeUi.runOnUiThread {
            activityGraph.navigator.navigateTo(EpisodeSheetRoute(EpisodeSheetParam(episodeId = episodeId, source = source)))
        }

        episodeSheetRobot
            .assertEpisodeSheetDisplayed()
    }
}
