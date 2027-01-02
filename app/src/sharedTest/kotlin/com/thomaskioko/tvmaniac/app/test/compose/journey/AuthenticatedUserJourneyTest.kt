package com.thomaskioko.tvmaniac.app.test.compose.journey

import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testing.integration.TEST_PROFILE_SLUG
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import com.thomaskioko.tvmaniac.testtags.notifications.NotificationRationaleTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import org.junit.Test

internal class AuthenticatedUserJourneyTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val unstartedTraktId = 555555L
    private val pilotEpisodeTraktId = 73640L
    private val secondEpisodeTraktId = 73641L
    private val thirdEpisodeTraktId = 73484L
    private val betterCallSaulTmdbId = 60059L
    private val favoritesListId = 1L
    private val animeListId = 2L
    private val favoritesListTraktId = 34223248L
    private val animeListTraktId = 34223402L
    private val leadActorName = "Bryan Cranston"

    @Test
    fun givenAuthenticatedUser_whenSignsIn_thenExploresSyncedSurfacesAndSignsOut() = runAppFlowTest {
        scenarios.stubUnauthenticatedState()

        // Verify public content on Discover
        discoverRobot
            .assertDiscoverScreenDisplayed()
            .assertExists(HomeTestTags.NAVIGATION_BAR)
            .assertFeaturedShowDisplayed(breakingBadTmdbId)
            .assertUpNextCardDoesNotExist(breakingBadTmdbId)
            .assertFeaturedPagerDisplayed()
            .assertFeaturedShowDisplayed(breakingBadTmdbId)
            .swipeFeaturedPagerLeft()
            .assertFeaturedShowDisplayed(betterCallSaulTmdbId)
            .swipeFeaturedPagerRight()
            .assertFeaturedShowDisplayed(breakingBadTmdbId)

        // Navigate to Profile and verify Sign In CTA
        homeRobot
            .clickProfileTab()
            .assertTabSelected(HomeTestTags.PROFILE_TAB)

        profileRobot
            .assertSignInButtonDisplayed()
            .also {
                scenarios.stubAuthenticatedSyncOnSignIn {
                    scenarios.traktLists.stubListItems(listId = favoritesListTraktId)
                    scenarios.traktLists.stubListItems(listId = animeListTraktId)
                }
            }
            .clickSignInButton()
            .onClick(NotificationRationaleTestTags.DISMISS_BUTTON)
            .assertUserCardDisplayed(slug = TEST_PROFILE_SLUG)

        // Verify synced surfaces appear after auth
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

        discoverRobot.clickUpNextMore()

        upNextRobot
            .assertUpNextScreenDisplayed()
            .assertEpisodeDisplayed(breakingBadTmdbId)
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .clickBackButton()

        discoverRobot.assertDiscoverScreenDisplayed()

        discoverRobot.clickStartWatchingMore()

        moreShowsRobot
            .assertMoreShowsScreenDisplayed()
            .assertTitleDisplayed("Start Watching")
            .assertShowCardDisplayed(unstartedTraktId)
            .pressBack()

        discoverRobot
            .assertDiscoverScreenDisplayed()
            .scrollToFeaturedPager()

        // Continue tracking and mark season watched
        homeRobot
            .clickMyShowsTab()
            .assertTabSelected(HomeTestTags.MY_SHOWS_TAB)

        watchlistRobot
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertShowTitleDisplayed("Breaking Bad")
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .assertStopTrackingButtonDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .clickContinueTrackingMarkWatched(pilotEpisodeTraktId)
            .assertContinueTrackingCardAtStart(pilotEpisodeTraktId)
            .clickContinueTrackingMarkWatched(pilotEpisodeTraktId)
            .assertContinueTrackingCardAtStart(secondEpisodeTraktId)
            .clickSeasonChip(seasonNumber = 1L)

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .scrollToMarkUnwatchedButton(pilotEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
            .clickMarkWatched(secondEpisodeTraktId)
            .scrollToMarkUnwatchedButton(secondEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
            .pressBack()

        showDetailsRobot
            .assertCrewChipDisplayed()
            .clickCastSeeAllButton()

        castListRobot
            .assertSheetDisplayed()
            .assertRowDisplayed(leadActorName)
            .clickCloseButton()
            .assertSheetDoesNotExist()

        showDetailsRobot
            .pressBack()

        watchlistRobot
            .assertMyShowsScreenDisplayed()

        // Open the episode from a Discover UpNext card, then its show
        homeRobot.clickDiscoverTab()
            .assertTabSelected(HomeTestTags.DISCOVER_TAB)

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .assertUpNextCardDisplayed(breakingBadTmdbId)
            .clickUpNextCard(breakingBadTmdbId)
            .assertEpisodeDetailsDisplayed()
            .clickShowLink()

        showDetailsRobot
            .assertStopTrackingButtonDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .pressBack()

        episodeDetailsRobot
            .assertEpisodeDetailsDisplayed()
            .clickBackButton()

        // UpNext Flow
        homeRobot
            .clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .assertProgressScreenDisplayed()
            .assertUpNextTabSelected()
            .assertLoadingIndicatorDoesNotExist()
            .assertUpNextPageDisplayed()
            .scrollToUpNextEpisode(breakingBadTmdbId)
            .assertUpNextEpisodeDisplayed(breakingBadTmdbId)

        episodeActionsRobot
            .holdRow(UpNextTestTags.episodeRow(breakingBadTmdbId))
            .assertMenuDisplayed()
            .clickMenuItem(EpisodeMenuItem.OpenShow)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .pressBack()

        progressRobot
            .scrollToUpNextEpisode(breakingBadTmdbId)
            .clickUpNextEpisodeRow(breakingBadTmdbId)
            .assertEpisodeDetailsDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .clickSeasonLink()

        seasonDetailsRobot
            .assertSeasonDetailsDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .scrollToMarkUnwatchedButton(pilotEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
            .clickBackButton()

        episodeDetailsRobot
            .clickBackButton()

        // Calendar Flow
        progressRobot
            .clickCalendarTab()
            .assertCalendarTabSelected()
            .waitForIdle()

        calendarRobot
            .assertLoadingIndicatorDoesNotExist()
            .assertCalendarScreenDisplayed()
            .assertWeekLabelDisplayed("Apr 19, 2026 - Apr 25, 2026")
            .clickNextWeek()
            .assertWeekLabelDisplayed("Apr 26, 2026 - May 2, 2026")

        progressRobot
            .clickUpNextTab()

        // Verify marked-watched updates propagate to the Up Next tab
        homeRobot.clickProgressTab()
            .assertTabSelected(HomeTestTags.PROGRESS_TAB)

        progressRobot
            .assertUpNextTabSelected()
            .assertLoadingIndicatorDoesNotExist()
            .assertUpNextPageDisplayed()
            .scrollToUpNextEpisode(breakingBadTmdbId)
            .assertUpNextEpisodeDisplayed(breakingBadTmdbId)

        upNextRobot
            .assertEpisodeMetaDisplayed(breakingBadTmdbId, "S01E03")
            .clickWatchedButton(breakingBadTmdbId)
            .assertWatchedRowDisplayed(thirdEpisodeTraktId)
            .assertEpisodeMetaDisplayed(breakingBadTmdbId, "S01E04")
            .assertWatchedRowDoesNotExist(thirdEpisodeTraktId)

        homeRobot
            .clickProfileTab()
            .assertTabSelected(HomeTestTags.PROFILE_TAB)

        profileRobot
            .assertUserNameDisplayed()
            .clickStatisticsRow(slug = TEST_PROFILE_SLUG)

        statisticsRobot
            .assertStatisticsScreenDisplayed()
            .clickBackButton()

        profileRobot
            .assertProfileScreenDisplayed()
            .scrollToUserLists(slug = TEST_PROFILE_SLUG)
            .assertUserListsRowDisplayed()
            .assertListCardDisplayed(favoritesListId)
            .assertListCardExists(animeListId)
            // Collapse the section, then expand it again
            .clickUserListsToggle()
            .assertUserListsRowDoesNotExist()
            .clickUserListsToggle()
            .assertUserListsRowDisplayed()
            .clickViewListsButton(slug = TEST_PROFILE_SLUG)

        listsRobot
            .assertListsScreenDisplayed()
            .assertListCardDisplayed(favoritesListId)
            .assertListCardDisplayed(animeListId)
            .clickBackButton()

        profileRobot
            .assertProfileScreenDisplayed()
            .clickSettingsButton()

        settingsRobot
            .assertSettingsScreenDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .openTraktPage()
            .scrollToTraktAccountRow()
            .clickTraktAccountRow()
            .assertLogoutDialogDisplayed()
            .clickLogoutConfirm()
            .assertLogoutDialogDoesNotExist()
            .scrollToTraktAccountRow()
            .assertTraktAccountButtonDisplayed()
            .clickBackButton()
            .clickBackButton()

        // Verify unauthenticated state
        profileRobot
            .assertSignInButtonDisplayed()
    }
}
