package com.thomaskioko.tvmaniac.app.test.compose.flows.episodetracking

import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testtags.calendar.CalendarTestTags
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import com.thomaskioko.tvmaniac.testtags.seasondetails.SeasonDetailsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import org.junit.Test

internal class EpisodeTrackingFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val secondEpisodeTraktId = 73641L

    @Test
    fun givenUpNextRow_whenMarkedUpToHere_thenConfirmsTheCountAndShowsTheNextEpisode() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        openUpNext()
        scenarios.upNext.stubProgressAfterPilotWatched(breakingBadTmdbId)

        episodeActionsRobot
            .holdRow(UpNextTestTags.episodeRow(breakingBadTmdbId))
            .assertMenuDisplayed()
            .clickMenuItem(EpisodeMenuItem.MarkUpToHere)
            .assertConfirmationMessage("Mark 1 episode as watched?")
            .clickConfirm()
            .assertConfirmationDoesNotExist()

        progressRobot
            .assertUpNextEpisodeMetaDisplayed(breakingBadTmdbId, "S01E03")
            .assertUpNextProgressCountDisplayed(breakingBadTmdbId, watched = 2, total = 9)
    }

    @Test
    fun givenUpNextRow_whenCheckButtonHeld_thenOpensTheDateSheetAndNotTheMenu() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        openUpNext()

        episodeActionsRobot.holdWithTouch(UpNextTestTags.watchedButton(breakingBadTmdbId))

        watchDateSelectionRobot.assertSheetDisplayed()
        episodeActionsRobot.assertMenuDoesNotExist()
    }

    @Test
    fun givenContinueWatchingList_whenRowHeld_thenOpensTheMenu() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)
        watchlistRobot
            .assertGridDisplayed()
            .clickLayoutMenuButton()
            .clickLayoutMenuItem(MyShowsTestTags.LAYOUT_MENU_ITEM_LIST_TEST_TAG)
            .assertListDisplayed()

        episodeActionsRobot
            .holdContinueWatchingListRow(breakingBadTmdbId)
            .assertMenuDisplayed()
            .assertMenuItemDisplayed(EpisodeMenuItem.MarkUpToHere)
    }

    @Test
    fun givenSeasonDetails_whenEpisodeRowHeld_thenOpensTheMenuWithoutOpenSeason() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        openUpNext()
        progressRobot
            .clickUpNextEpisodeRow(breakingBadTmdbId)
            .clickSeasonLink()
        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .scrollToEpisodeRow(secondEpisodeTraktId)

        episodeActionsRobot
            .holdRow(SeasonDetailsTestTags.episodeRow(secondEpisodeTraktId))
            .assertMenuDisplayed()
            .assertMenuItemDisplayed(EpisodeMenuItem.MarkUpToHere)
            .assertMenuItemDoesNotExist(EpisodeMenuItem.OpenSeason)
    }

    @Test
    fun givenContinueTrackingCard_whenHeld_thenOpensTheMenu() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)
        watchlistRobot.clickShowCard(breakingBadTmdbId)
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingEpisodeDisplayed(secondEpisodeTraktId)

        episodeActionsRobot
            .holdRow(ShowDetailsTestTags.continueTrackingCard(secondEpisodeTraktId))
            .assertMenuDisplayed()
            .assertMenuItemDisplayed(EpisodeMenuItem.MarkUpToHere)
    }

    @Test
    fun givenContinueTrackingCard_whenItsMenuButtonIsTapped_thenOpensTheMenu() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)
        watchlistRobot.clickShowCard(breakingBadTmdbId)
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingEpisodeDisplayed(secondEpisodeTraktId)
            .clickContinueTrackingMenuButton(secondEpisodeTraktId)

        episodeActionsRobot
            .assertMenuDisplayed()
            .assertMenuItemDisplayed(EpisodeMenuItem.MarkUpToHere)
    }

    @Test
    fun givenCalendarRow_whenHeld_thenOpensTheMenu() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        scenarios.calendar.stubWeek()
        rootRobot.dismissNotificationRationale()
        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)
        progressRobot
            .clickCalendarTab()
            .assertCalendarTabSelected()
        calendarRobot.assertCalendarScreenDisplayed()

        episodeActionsRobot
            .holdRow(CalendarTestTags.episodeCard(breakingBadTmdbId))
            .assertMenuDisplayed()
            .assertMenuItemDisplayed(EpisodeMenuItem.OpenShow)
    }

    private fun AppFlowScope.openUpNext() {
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
        progressRobot.scrollToUpNextEpisode(breakingBadTmdbId)
    }
}
