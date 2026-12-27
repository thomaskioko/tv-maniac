package com.thomaskioko.tvmaniac.app.test.compose.flows.episodedetails

import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import org.junit.Test

internal class EpisodeDetailsFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val seasonNumber = 1L
    private val pilotEpisodeId = 73640L
    private val pilotTitle = "Pilot"
    private val secondEpisodeTitle = "Cat's in the Bag..."
    private val secondSeasonNumber = 2L
    private val secondSeasonEpisodeId = 73490L
    private val secondSeasonEpisodeTitle = "Grilled"
    private val pilotGuestStarId = 61535L

    @Test
    fun shouldShowTheNextEpisodeGivenASwipeOnALinkedEpisode() = runAppFlowTest {
        openLinkedPilot()

        episodeDetailsRobot
            .swipeToNextEpisode()
            .assertTitleDisplayed(secondEpisodeTitle)
            .clickBackButton()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertEpisodeRowDisplayed(pilotEpisodeId)
    }

    @Test
    fun shouldShowAnEpisodeOfAnotherSeasonGivenItIsChosenInThePicker() = runAppFlowTest {
        openLinkedPilot()

        episodeDetailsRobot
            .openPicker()
            .choosePickerSeason(secondSeasonNumber)
            .choosePickerEpisode(secondSeasonEpisodeId)
            .assertTitleDisplayed(secondSeasonEpisodeTitle)
    }

    @Test
    fun shouldListEveryWatchGivenTheEpisodeIsMarkedAndWatchedAgain() = runAppFlowTest {
        openLinkedPilot()

        episodeDetailsRobot
            .assertWatchCount(0)
            .clickCheckButton()
            .assertWatchCount(1)
            .clickWatchAgain()
            .assertWatchCount(2)
            .openFirstWatchMenu()
            .clickRemoveFromHistory()
            .confirmRemoveWatch()
            .assertWatchCount(0)
    }

    @Test
    fun shouldReturnToTheEpisodeGivenBackFromItsSeason() = runAppFlowTest {
        openLinkedPilot()

        episodeDetailsRobot
            .assertCastCardDisplayed(pilotGuestStarId)
            .clickSeasonLink()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertEpisodeRowDisplayed(pilotEpisodeId)
            .clickBackButton()

        episodeDetailsRobot
            .assertEpisodeDetailsDisplayed()
            .assertTitleDisplayed(pilotTitle)
    }

    private fun AppFlowScope.openLinkedPilot() {
        discoverRobot.assertFeaturedPagerDisplayed()

        openLink("tvmaniac://show/$breakingBadTmdbId")
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickSeasonChip(seasonNumber = seasonNumber)
        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertEpisodeRowDisplayed(pilotEpisodeId)

        openLink("tvmaniac://episode/$breakingBadTmdbId/$seasonNumber/1")
        episodeDetailsRobot
            .assertEpisodeDetailsDisplayed()
            .assertTitleDisplayed(pilotTitle)
    }

    private fun AppFlowScope.openLink(url: String) {
        composeUi.runOnUiThread { activityGraph.rootPresenter.onDeepLinkUrl(url) }
    }
}
