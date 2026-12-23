package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.calendar.CalendarTestTags

@OptIn(ExperimentalTestApi::class)
internal class CalendarRobot(composeUi: ComposeUiTest) : BaseRobot<CalendarRobot>(composeUi) {

    fun assertCalendarScreenDisplayed() = apply {
        assertDisplayed(CalendarTestTags.SCREEN_TEST_TAG)
    }

    fun assertLoadingIndicatorDisplayed() = apply {
        assertDisplayed(CalendarTestTags.LOADING_INDICATOR)
    }

    fun assertLoadingIndicatorDoesNotExist() = apply {
        assertDoesNotExist(CalendarTestTags.LOADING_INDICATOR)
    }

    fun assertLoggedOutStateDisplayed() = apply {
        assertDisplayed(CalendarTestTags.LOGGED_OUT_STATE_TEST_TAG)
    }

    fun assertLockedStateDisplayed() = apply {
        assertDisplayed(CalendarTestTags.LOCKED_STATE_TEST_TAG)
    }

    fun assertEmptyStateDisplayed() = apply {
        assertDisplayed(CalendarTestTags.EMPTY_STATE_TEST_TAG)
    }

    fun assertWeekLabelDisplayed(text: String) = apply {
        assertDisplayed(CalendarTestTags.WEEK_LABEL)
        assertTextEquals(CalendarTestTags.WEEK_LABEL, text)
    }

    fun assertDateHeaderDisplayed(text: String) = apply {
        awaitMatcherAtLeastOne(hasTestTag(CalendarTestTags.dateHeader(text)), timeoutMillis = 15_000)
    }

    fun assertAdditionalEpisodesCountDisplayed(showId: Long, expectedText: String) = apply {
        val tag = CalendarTestTags.additionalEpisodesCount(showId)
        assertDisplayed(tag)
        assertNodeHasText(tag, expectedText)
    }

    fun scrollToAdditionalEpisodesCount(showId: Long) = apply {
        val tag = CalendarTestTags.additionalEpisodesCount(showId)
        scrollDownUntilTag(CalendarTestTags.SCREEN_TEST_TAG, tag)
    }

    fun clickNextWeek() = apply {
        click(CalendarTestTags.NEXT_WEEK_BUTTON)
    }

    fun assertEpisodeCardDisplayed(showId: Long) = apply {
        val tag = CalendarTestTags.episodeCard(showId)
        assertExists(tag)
    }

    fun scrollToEpisodeCard(showId: Long) = apply {
        val tag = CalendarTestTags.episodeCard(showId)
        scrollDownUntilTag(CalendarTestTags.SCREEN_TEST_TAG, tag)
    }

    fun clickEpisodeCard(showId: Long) = apply {
        click(CalendarTestTags.episodeCard(showId))
    }

    fun assertEpisodeCardDoesNotExist(showId: Long) = apply {
        assertDoesNotExist(CalendarTestTags.episodeCard(showId))
    }
}
