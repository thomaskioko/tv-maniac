package com.thomaskioko.tvmaniac.app.test.compose.flows.episodedetails

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testing.integration.TEST_PROFILE_SLUG
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class EpisodeEntryFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val pilotTitle = "Pilot"
    private val secondEpisodeId = 73641L
    private val secondEpisodeTitle = "Cat's in the Bag..."

    @Test
    fun shouldShowTheEpisodeGivenItsContinueTrackingCardIsTapped() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)
        watchlistRobot.clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickContinueTrackingCard(secondEpisodeId)

        episodeDetailsRobot
            .assertEpisodeDetailsDisplayed()
            .assertTitleDisplayed(secondEpisodeTitle)
    }

    @Test
    fun shouldShowTheEpisodeGivenItsRecentlyWatchedCardIsTapped() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot
            .clickProfileTab()
            .assertTabSelected(HomeTestTags.PROFILE_TAB)

        profileRobot
            .assertUserNameDisplayed()
            .scrollToRecentlyWatched(slug = TEST_PROFILE_SLUG)
            .clickRecentlyWatchedCard(breakingBadTmdbId)

        episodeDetailsRobot
            .assertEpisodeDetailsDisplayed()
            .assertTitleDisplayed(pilotTitle)
    }
}
