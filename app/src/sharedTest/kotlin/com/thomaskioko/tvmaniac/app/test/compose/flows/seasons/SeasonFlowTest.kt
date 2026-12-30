package com.thomaskioko.tvmaniac.app.test.compose.flows.seasons

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.AppFlowScope
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import com.thomaskioko.tvmaniac.testtags.watchdateselection.WatchDateSelectionTestTags
import org.junit.Test

internal class SeasonFlowTest : BaseAppFlowTest() {

    private val breakingBadTmdbId = 1396L
    private val pilotEpisodeTraktId = 73640L
    private val secondEpisodeTraktId = 73641L
    private val thirdEpisodeTraktId = 73484L
    private val sixthEpisodeTraktId = 73487L
    private val lastEpisodeTraktId = 73488L
    private val seasonTwoFirstEpisodeTraktId = 73489L
    private val ratedScoreValue = 8

    @Test
    fun seasonUserJourney() = runAppFlowTest {
        scenarios.settings.enableCustomWatchDate()
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        // 1. Mark episode as watched & check continue tracking
        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
            .scrollToEpisodeRow(pilotEpisodeTraktId)
            .assertEpisodeRowDisplayed(pilotEpisodeTraktId)
            .clickMarkWatched(pilotEpisodeTraktId)

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
            .clickBackButton()

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingEpisodeDisplayed(secondEpisodeTraktId)

        // 2. Unwatch episode - Dismiss & Confirm
        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .clickMarkUnwatched(pilotEpisodeTraktId)
            .assertUnwatchEpisodeDialogDisplayed()
            .clickUnwatchEpisodeDismiss()
            .assertUnwatchEpisodeDialogDoesNotExist()
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
            .clickMarkUnwatched(pilotEpisodeTraktId)
            .clickUnwatchEpisodeConfirm()
            .assertUnwatchEpisodeDialogDoesNotExist()
            .assertMarkWatchedDisplayed(pilotEpisodeTraktId)

        // 3. Mark episode with predecessors - Dismiss (Just this)
        seasonDetailsRobot
            .clickMarkWatched(secondEpisodeTraktId)
            .assertMarkPreviousEpisodesDialogDisplayed()
            .clickMarkPreviousEpisodesDismiss()
            .assertMarkPreviousEpisodesDialogDoesNotExist()

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
            .assertMarkWatchedDisplayed(pilotEpisodeTraktId)

        // 4. Mark with predecessors - Confirm (Mark All Previous)
        // Reset state for second episode first
        seasonDetailsRobot
            .clickMarkUnwatched(secondEpisodeTraktId)
            .clickUnwatchEpisodeConfirm()
            .clickMarkWatched(secondEpisodeTraktId)
            .clickMarkPreviousEpisodesConfirm()
            .assertMarkPreviousEpisodesDialogDoesNotExist()

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .assertMarkUnwatchedDisplayed(pilotEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
            .clickBackButton()

        // 5. Verify Continue Tracking
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingEpisodeDisplayed(thirdEpisodeTraktId)
            .clickSeasonChip(seasonNumber = 2L)

        // 6. Multi-Season flow - Mark Previous Seasons
        seasonDetailsRobot
            .scrollToEpisodeRow(seasonTwoFirstEpisodeTraktId)
            .assertEpisodeRowDisplayed(seasonTwoFirstEpisodeTraktId)
            .clickSeasonWatchedToggle()
            .assertMarkPreviousSeasonsDialogDisplayed()
            .clickMarkPreviousSeasonsConfirm()
            .assertMarkPreviousSeasonsDialogDoesNotExist()

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .assertMarkUnwatchedDisplayed(seasonTwoFirstEpisodeTraktId)
            .clickBackButton()

        // 7. Continue Tracking stays visible with every episode watched
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingEpisodeDisplayed(seasonTwoFirstEpisodeTraktId)

        // 8. Unwatch Season
        showDetailsRobot
            .clickSeasonChip(seasonNumber = 2L)

        seasonDetailsRobot
            .clickSeasonWatchedToggle()
            .assertUnwatchSeasonDialogDisplayed()
            .clickUnwatchSeasonConfirm()
            .assertUnwatchSeasonDialogDoesNotExist()
            .assertMarkWatchedDisplayed(seasonTwoFirstEpisodeTraktId)
    }

    @Test
    fun givenUnairedSeason_whenTmdbAnswers404_thenShowLoadsAndSeasonShowsUnairedMessage() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()
        scenarios.discover.stubUnairedSecondSeason()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        scenarios.discover.stubRemovedSecondSeason()
        showDetailsRobot.clickRefreshButton()
        rootRobot.assertNoSnackbarDisplayed()

        showDetailsRobot
            .assertContinueTrackingEpisodeDisplayed(pilotEpisodeTraktId)
            .clickSeasonChip(seasonNumber = 2L)
            .assertSeasonDetailsDisplayed()
            .assertUnairedMessageDisplayed()

        rootRobot.assertNoSnackbarDisplayed()
        seasonDetailsRobot.assertUnairedMessageDisplayed()
    }

    @Test
    fun givenSeasonDetails_whenMarkWatchedLongPressed_thenWatchDateSheetOpens() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .longPressMarkWatched(secondEpisodeTraktId)

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .scrollToMarkUnwatchedButton(secondEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
    }

    @Test
    fun givenWatchDateSheet_whenOptionsSelectedAndSheetClosed_thenEpisodeStaysUnwatched() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .longPressMarkWatched(secondEpisodeTraktId)

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickUnknownDate()
            .assertSelected(WatchDateSelectionTestTags.UNKNOWN_DATE)
            .assertNotSelected(WatchDateSelectionTestTags.JUST_NOW)
            .clickJustNow()
            .assertSelected(WatchDateSelectionTestTags.JUST_NOW)
            .assertNotSelected(WatchDateSelectionTestTags.UNKNOWN_DATE)
            .clickClose()
            .assertSheetDoesNotExist()

        seasonDetailsRobot
            .scrollToMarkWatchedButton(secondEpisodeTraktId)
            .assertMarkWatchedDisplayed(secondEpisodeTraktId)
    }

    @Test
    fun givenNoUnwatchedPreviousSeasons_whenSeasonToggledWatched_thenConfirmationDialogGatesTheWrite() = runAppFlowTest {
        scenarios.settings.enableCustomWatchDate()
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()
            .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)

        seasonDetailsRobot
            .clickSeasonWatchedToggle()
            .assertWatchSeasonDialogDisplayed()
            .clickWatchSeasonDismiss()
            .assertWatchSeasonDialogDoesNotExist()
            .scrollToMarkWatchedButton(secondEpisodeTraktId)
            .assertMarkWatchedDisplayed(secondEpisodeTraktId)

        seasonDetailsRobot
            .clickSeasonWatchedToggle()
            .assertWatchSeasonDialogDisplayed()
            .clickWatchSeasonConfirm()
            .assertWatchSeasonDialogDoesNotExist()

        watchDateSelectionRobot
            .assertSheetDisplayed()
            .clickJustNow()
            .clickConfirm()

        seasonDetailsRobot
            .scrollToMarkUnwatchedButton(secondEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
    }

    @Test
    fun givenUnwatchedPreviousEpisodes_whenBackPressedInTheQuestion_thenNoEpisodeIsMarked() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .scrollToMarkWatchedButton(secondEpisodeTraktId)
            .clickMarkWatched(secondEpisodeTraktId)
            .assertMarkPreviousEpisodesDialogDisplayed()
            .pressBackOnDialog()
            .assertMarkPreviousEpisodesDialogDoesNotExist()
            .assertMarkWatchedDisplayed(secondEpisodeTraktId)
            .scrollToMarkWatchedButton(pilotEpisodeTraktId)
            .assertMarkWatchedDisplayed(pilotEpisodeTraktId)
    }

    @Test
    fun givenUnwatchedPreviousSeason_whenBackPressedInTheQuestion_thenNoEpisodeIsMarked() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 2L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .clickSeasonWatchedToggle()
            .assertMarkPreviousSeasonsDialogDisplayed()
            .pressBackOnDialog()
            .assertMarkPreviousSeasonsDialogDoesNotExist()
            .scrollToMarkWatchedButton(seasonTwoFirstEpisodeTraktId)
            .assertMarkWatchedDisplayed(seasonTwoFirstEpisodeTraktId)
            .clickBackButton()

        assertFirstSeasonIsUnwatched()
    }

    @Test
    fun givenUnwatchedPreviousSeason_whenJustThisSeasonSelected_thenOnlyThatSeasonIsMarked() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 2L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .clickSeasonWatchedToggle()
            .assertMarkPreviousSeasonsDialogDisplayed()
            .clickMarkPreviousSeasonsDismiss()
            .assertMarkPreviousSeasonsDialogDoesNotExist()

        seasonDetailsRobot
            .scrollToMarkUnwatchedButton(seasonTwoFirstEpisodeTraktId)
            .assertMarkUnwatchedDisplayed(seasonTwoFirstEpisodeTraktId)
            .clickBackButton()

        assertFirstSeasonIsUnwatched()
    }

    @Test
    fun givenSkippedEpisode_whenShowDetailsOpens_thenContinueTrackingStartsAtTheEpisodeAfterTheLastWatched() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .scrollToMarkWatchedButton(secondEpisodeTraktId)
            .clickMarkWatched(secondEpisodeTraktId)
            .assertMarkPreviousEpisodesDialogDisplayed()
            .clickMarkPreviousEpisodesDismiss()
            .assertMarkUnwatchedDisplayed(secondEpisodeTraktId)
            .clickBackButton()

        showDetailsRobot
            .assertContinueTrackingSectionDisplayed()
            .assertContinueTrackingCardAtStart(thirdEpisodeTraktId)
    }

    @Test
    fun givenLastEpisodeOfSeason_whenMarkedWatched_thenContinueTrackingStartsAtTheNextSeason() = runAppFlowTest {
        scenarios.discover.stubBrowseGraph()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)
        trackShow()

        showDetailsRobot
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        seasonDetailsRobot
            .scrollToMarkWatchedButton(sixthEpisodeTraktId)
            .clickMarkWatched(sixthEpisodeTraktId)
            .assertMarkPreviousEpisodesDialogDisplayed()
            .clickMarkPreviousEpisodesConfirm()
            .assertMarkUnwatchedDisplayed(sixthEpisodeTraktId)
            .clickBackButton()

        showDetailsRobot
            .clickContinueTrackingMarkWatched(lastEpisodeTraktId)
            .assertContinueTrackingCardAtStart(seasonTwoFirstEpisodeTraktId)
    }

    @Test
    fun givenAuthenticatedUser_whenSeasonRated_thenRatingPersistsAndCanBeCleared() = runAppFlowTest {
        scenarios.stubTmdb()
        scenarios.stubActiveProvider(SyncProviderSource.TRAKT)

        rootRobot.dismissNotificationRationale()

        discoverRobot
            .assertFeaturedPagerDisplayed()
            .clickShowCard(breakingBadTmdbId)

        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()
            .clickRateButton()

        ratingSheetRobot
            .assertSheetDisplayed()
            .assertClearRatingButtonDoesNotExist()
            .clickScore(ratedScoreValue)
            .assertClearRatingButtonDisplayed()
            .clickClearRatingButton()
            .assertClearRatingButtonDoesNotExist()
    }

    private fun AppFlowScope.assertFirstSeasonIsUnwatched() {
        showDetailsRobot
            .assertShowDetailsDisplayed()
            .clickSeasonChip(seasonNumber = 1L)
            .assertSeasonDetailsDisplayed()

        listOf(pilotEpisodeTraktId, secondEpisodeTraktId, thirdEpisodeTraktId).forEach { episodeId ->
            seasonDetailsRobot
                .scrollToMarkWatchedButton(episodeId)
                .assertMarkWatchedDisplayed(episodeId)
        }
    }
}
