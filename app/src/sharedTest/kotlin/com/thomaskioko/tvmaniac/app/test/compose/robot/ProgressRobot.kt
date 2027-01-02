package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.progress.ProgressTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import org.junit.Assert.assertTrue

@OptIn(ExperimentalTestApi::class)
internal class ProgressRobot(composeUi: ComposeUiTest) : BaseRobot<ProgressRobot>(composeUi) {

    fun assertProgressScreenDisplayed() = apply {
        assertDisplayed(ProgressTestTags.SCREEN_TEST_TAG)
    }

    fun assertTitleDisplayed(title: String) = apply {
        assertTextEquals(ProgressTestTags.PROGRESS_TITLE, title)
    }

    fun assertUpNextEmptyStateDisplayed() = apply {
        assertDisplayed(UpNextTestTags.EMPTY_STATE_TEST_TAG)
    }

    fun assertLoadingIndicatorDisplayed() = apply {
        assertDisplayed(ProgressTestTags.PROGRESS_INDICATOR)
    }

    fun assertLoadingIndicatorDoesNotExist() = apply {
        assertDoesNotExist(ProgressTestTags.PROGRESS_INDICATOR)
    }

    fun assertUpNextTabSelected() = apply {
        assertSelected(ProgressTestTags.UPNEXT_TAB)
    }

    fun assertCalendarTabSelected() = apply {
        assertSelected(ProgressTestTags.CALENDAR_TAB)
    }

    fun assertUpNextPageDisplayed() = apply {
        assertDisplayed(UpNextTestTags.SCREEN_TEST_TAG)
    }

    fun scrollToUpNextEpisode(traktId: Long) = apply {
        val tag = UpNextTestTags.episodeRow(traktId)
        scrollDownUntilTag(UpNextTestTags.PAGE_LIST_TEST_TAG, tag)
    }

    fun assertUpNextEpisodeDisplayed(traktId: Long) = apply {
        assertDisplayed(UpNextTestTags.episodeRow(traktId))
    }

    fun assertStartWatchingTitleIsBetween(startedShowId: Long, unstartedShowId: Long) = apply {
        assertUpNextEpisodeDisplayed(startedShowId)
        val started = topOf(UpNextTestTags.episodeRow(startedShowId)).single()
        assertTrue("The started show is not above the title.", topOf(UpNextTestTags.START_WATCHING_TITLE).all { it > started })

        scrollToUpNextEpisode(unstartedShowId)
        composeUi.onNodeWithTag(UpNextTestTags.START_WATCHING_TITLE).assert(isHeading()).assertTextEquals("Start Watching")
        assertUpNextEpisodeIsUnderStartWatching(unstartedShowId)
    }

    fun assertUpNextEpisodeIsUnderStartWatching(unstartedShowId: Long) = apply {
        val title = topOf(UpNextTestTags.START_WATCHING_TITLE).single()
        val unstarted = topOf(UpNextTestTags.episodeRow(unstartedShowId)).single()
        assertTrue("The unstarted show is not below the title.", unstarted > title)
    }

    private fun topOf(tag: String) = composeUi.onAllNodesWithTag(tag).fetchSemanticsNodes().map { it.positionInRoot.y }

    fun assertUpNextEpisodeDoesNotExist(traktId: Long) = apply {
        assertDoesNotExist(UpNextTestTags.episodeRow(traktId))
    }

    fun assertUpNextEpisodeMetaDisplayed(traktId: Long, formattedEpisodeNumber: String) = apply {
        assertNodeIsDescribedAs(UpNextTestTags.episodeRow(traktId), formattedEpisodeNumber)
    }

    fun assertUpNextProgressCountDisplayed(traktId: Long, watched: Int, total: Int) = apply {
        assertNodeIsDescribedAs(UpNextTestTags.episodeRow(traktId), "$watched of $total episodes watched")
    }

    fun clickUpNextWatchedButton(traktId: Long) = apply {
        click(UpNextTestTags.watchedButton(traktId))
    }

    fun clickUpNextEpisodeRow(traktId: Long): EpisodeDetailsRobot {
        click(UpNextTestTags.episodeRow(traktId))
        return EpisodeDetailsRobot(composeUi)
    }

    fun clickUpcomingTab() = apply {
        click(ProgressTestTags.UPCOMING_TAB)
        assertSelected(ProgressTestTags.UPCOMING_TAB)
    }

    fun clickCalendarTab() = apply {
        click(ProgressTestTags.CALENDAR_TAB)
    }

    fun clickUpNextTab() = apply {
        click(ProgressTestTags.UPNEXT_TAB)
    }

    fun swipeLeftPager() = apply {
        swipeLeft(ProgressTestTags.HORIZONTAL_PAGER)
        waitForIdle()
    }

    fun swipeRightPager() = apply {
        swipeRight(ProgressTestTags.HORIZONTAL_PAGER)
        waitForIdle()
    }
}
