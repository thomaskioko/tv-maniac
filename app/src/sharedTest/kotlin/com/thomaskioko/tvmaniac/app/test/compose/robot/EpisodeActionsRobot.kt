package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags

@OptIn(ExperimentalTestApi::class)
internal class EpisodeActionsRobot(composeUi: ComposeUiTest) : BaseRobot<EpisodeActionsRobot>(composeUi) {

    fun holdRow(rowTag: String) = apply {
        longClick(rowTag)
    }

    fun holdContinueWatchingListRow(showId: Long) = apply {
        val tag = MyShowsTestTags.showCard(showId)
        scrollDownUntilTag(MyShowsTestTags.MY_SHOWS_LIST_TEST_TAG, tag)
        longClick(tag)
    }

    fun holdWithTouch(tag: String) = apply {
        longClickWithTouch(tag)
    }

    fun assertMenuDisplayed() = apply {
        assertDisplayed(EpisodeActionsTestTags.MENU)
    }

    fun assertMenuDoesNotExist() = apply {
        assertDoesNotExist(EpisodeActionsTestTags.MENU)
    }

    fun assertMenuItemDisplayed(item: EpisodeMenuItem) = apply {
        assertDisplayed(EpisodeActionsTestTags.menuItem(item.name))
    }

    fun assertMenuItemDoesNotExist(item: EpisodeMenuItem) = apply {
        assertDoesNotExist(EpisodeActionsTestTags.menuItem(item.name))
    }

    fun clickMenuItem(item: EpisodeMenuItem) = apply {
        click(EpisodeActionsTestTags.menuItem(item.name))
    }

    fun assertConfirmationMessage(message: String) = apply {
        assertDisplayed(EpisodeActionsTestTags.CONFIRMATION_SHEET)
        assertNodeHasText(EpisodeActionsTestTags.CONFIRMATION_MESSAGE, message)
    }

    fun clickConfirm() = apply {
        click(EpisodeActionsTestTags.CONFIRMATION_CONFIRM)
    }

    fun assertConfirmationDoesNotExist() = apply {
        assertDoesNotExist(EpisodeActionsTestTags.CONFIRMATION_SHEET)
    }
}
