package com.thomaskioko.tvmaniac.app.test.compose.flows.upnext

import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class UpNextFlowTests : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val pilotEpisodeTraktId = 73640L
    private val unstartedTmdbId = 555555L

    @Test
    fun upNextUserJourney() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        navigateToUpNext()

        homeRobot
            .assertTabNameDisplayed(HomeTestTags.PROGRESS_TAB, "Up Next")

        // 1. Verify Episode Row & Meta
        progressRobot
            .assertTitleDisplayed("Up Next")
            .assertUpNextTabSelected()
            .assertUpNextPageDisplayed()
            .scrollToUpNextEpisode(breakingBadTmdbId)
            .assertUpNextEpisodeDisplayed(breakingBadTmdbId)
            .assertUpNextEpisodeMetaDisplayed(breakingBadTmdbId, "S01E02")
            .assertUpNextProgressCountDisplayed(breakingBadTmdbId, watched = 1, total = 9)
            .clickUpNextEpisodeRow(breakingBadTmdbId)
            .assertEpisodeDetailsDisplayed()
            .clickSeasonLink()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .clickBackButton()

        episodeDetailsRobot
            .clickBackButton()

        // 3. Mark Watched & Verify advancement
        scenarios.upNext.stubProgressAfterPilotWatched(breakingBadTmdbId)

        progressRobot
            .scrollToUpNextEpisode(breakingBadTmdbId)
            .clickUpNextWatchedButton(breakingBadTmdbId)
            .assertUpNextEpisodeMetaDisplayed(breakingBadTmdbId, "S01E03")
            .assertUpNextProgressCountDisplayed(breakingBadTmdbId, watched = 2, total = 9)
            // 4. Verify in Season Details
            .clickUpNextEpisodeRow(breakingBadTmdbId)
            .assertEpisodeDetailsDisplayed()
            .clickSeasonLink()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
    }

    @Test
    fun givenUnstartedShowOnTraktWatchlist_whenFirstEpisodeMarked_thenShowsNextEpisodeInTheSamePlace() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()

        navigateToUpNext()

        progressRobot
            .assertUpNextTabSelected()
            .assertStartWatchingTitleIsBetween(breakingBadTmdbId, unstartedTmdbId)
            .scrollToUpNextEpisode(unstartedTmdbId)
            .assertUpNextEpisodeMetaDisplayed(unstartedTmdbId, "S01E01")
            .clickUpNextWatchedButton(unstartedTmdbId)
            .assertUpNextEpisodeMetaDisplayed(unstartedTmdbId, "S01E02")
            .assertUpNextEpisodeIsUnderStartWatching(unstartedTmdbId)
    }

    private fun AppFlowScope.navigateToUpNext() {
        rootRobot
            .dismissNotificationRationale()

        discoverRobot
            .assertDiscoverScreenDisplayed()

        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot
            .scrollToShowCard(breakingBadTmdbId)
            .assertShowCardDisplayed(breakingBadTmdbId)

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)
    }
}
