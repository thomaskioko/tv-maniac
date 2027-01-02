package com.thomaskioko.tvmaniac.app.test.compose.flows.upcoming

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class UpcomingFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L

    @Test
    fun givenNoAccount_whenShowIsTracked_thenUpcomingListsItsNextEpisodeAndOpensTheShow() = runAppFlowTest {
        scenarios.stubUnauthenticatedJourney()
        scenarios.discover.stubSecondSeasonEpisodeDate(breakingBadTmdbId, isoDate = "2026-04-21")

        homeRobot.clickProgressTab()
        progressRobot.clickUpcomingTab()
        upcomingRobot.assertEmptyStateDisplayed()

        homeRobot
            .clickDiscoverTab()
            .assertTabSelected(HomeTestTags.DISCOVER_TAB)
        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
            .assertTrackButtonDisplayed()
            .clickTrackButton()
            .assertStopTrackingButtonDisplayed()
            .pressBack()

        homeRobot.clickProgressTab()
        upcomingRobot
            .assertGroupDisplayed("Next Week")
            .assertShowIsDescribedAs(breakingBadTmdbId, "Breaking Bad, S02E02, Tue, Apr 21, 2 days")
            .clickShow(breakingBadTmdbId)

        showDetailsRobot.assertStopTrackingButtonDisplayed()
    }
}
