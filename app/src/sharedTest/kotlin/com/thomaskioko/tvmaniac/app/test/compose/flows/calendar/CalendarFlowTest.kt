package com.thomaskioko.tvmaniac.app.test.compose.flows.calendar

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.presentation.episodedetail.EpisodeSheetActionItem
import com.thomaskioko.tvmaniac.testing.integration.TEST_NEXT_WEEK
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class CalendarFlowTest : BaseAppFlowTest() {

    @Test
    fun givenUnauthenticatedUser_whenNavigatesToCalendar_thenShowsLoginPrompt() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertDiscoverScreenDisplayed()

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .assertProgressScreenDisplayed()
            .clickCalendarTab()
            .assertCalendarTabSelected()

        calendarRobot
            .assertLoggedOutStateDisplayed()
            .assertTextDisplayed("Sign in to see your calendar")
    }

    @Test
    fun authenticatedUserCalendarJourney() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertDiscoverScreenDisplayed()

        scenarios.stubLibrarySyncEndpoints(SyncProviderSource.TRAKT)
        scenarios.stubWatchlistSyncEndpoints(SyncProviderSource.TRAKT)
        scenarios.signInAndDismissRationale()

        scenarios.calendar.stubWeek()
        scenarios.calendar.stubWeek(weekStart = TEST_NEXT_WEEK)

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .assertProgressScreenDisplayed()
            .clickCalendarTab()
            .assertCalendarTabSelected()

        // Assert Current Week
        calendarRobot
            .assertCalendarScreenDisplayed()
            .assertWeekLabelDisplayed("Apr 19, 2026 - Apr 25, 2026")
            .assertDateHeaderDisplayed("Today, Apr 19, 2026")
            .assertTextDisplayed("Breaking Bad")
            .scrollToAdditionalEpisodesCount(showId = 1396L)
            .assertAdditionalEpisodesCountDisplayed(showId = 1396L, expectedText = "+1 episodes")
            .clickNextWeek()
            .assertWeekLabelDisplayed("Apr 26, 2026 - May 2, 2026")
            .assertEmptyStateDisplayed()
            .assertEpisodeCardDoesNotExist(1399L)
            .assertEpisodeCardDoesNotExist(1396L)
    }

    @Test
    fun givenAuthenticatedUser_whenEpisodeCardClicked_thenShowsTheEpisode() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        scenarios.calendar.stubWeek()

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .clickCalendarTab()
            .assertCalendarTabSelected()

        calendarRobot
            .assertCalendarScreenDisplayed()
            .clickEpisodeCard(showId = 1396L)

        episodeSheetRobot
            .assertEpisodeSheetDisplayed()
            .assertActionItemDisplayed(EpisodeSheetActionItem.MARK_WATCHED)
    }

    @Test
    fun givenAuthenticatedUser_whenNoEpisodesScheduled_thenShowsEmptyState() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot.assertDiscoverScreenDisplayed()

        scenarios.signInAndDismissRationale()

        scenarios.calendar.stubEmptyWeek()

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .clickCalendarTab()
            .assertCalendarTabSelected()

        calendarRobot
            .assertEmptyStateDisplayed()
            .assertTextDisplayed("Nothing to see here")
    }

    @Test
    fun givenAuthenticatedUser_whenCalendarFetchFails_thenShowsErrorSnackbar() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot.assertDiscoverScreenDisplayed()

        scenarios.signInAndDismissRationale()

        scenarios.calendar.stubWeekError()

        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .clickCalendarTab()
            .assertCalendarTabSelected()

        calendarRobot
            .assertWeekLabelDisplayed("Apr 19, 2026 - Apr 25, 2026")
            .assertTextDisplayed("Couldn't load the calendar. Trakt no longer has this item.", substring = true)
    }
}
