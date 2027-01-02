package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags

@OptIn(ExperimentalTestApi::class)
internal class UpNextRobot(composeUi: ComposeUiTest) : BaseRobot<UpNextRobot>(composeUi) {

    fun assertUpNextScreenDisplayed() = apply {
        assertDisplayed(UpNextTestTags.SCREEN_TEST_TAG)
    }

    fun assertEpisodeDisplayed(traktId: Long) = apply {
        scrollDownUntilTag(UpNextTestTags.PAGE_LIST_TEST_TAG, UpNextTestTags.episodeRow(traktId))
        assertDisplayed(UpNextTestTags.episodeRow(traktId))
    }

    fun clickWatchedButton(traktId: Long) = apply {
        click(UpNextTestTags.watchedButton(traktId))
    }

    fun assertWatchedRowDisplayed(episodeId: Long) = apply {
        assertDisplayed(EpisodeActionsTestTags.watchedRow(episodeId))
    }

    fun assertWatchedRowDoesNotExist(episodeId: Long) = apply {
        assertDoesNotExist(EpisodeActionsTestTags.watchedRow(episodeId))
    }

    fun assertEpisodeMetaDisplayed(traktId: Long, formattedEpisodeNumber: String) = apply {
        assertNodeIsDescribedAs(UpNextTestTags.episodeRow(traktId), formattedEpisodeNumber)
    }

    fun clickBackButton() = apply {
        click(UpNextTestTags.BACK_BUTTON_TEST_TAG)
    }
}
