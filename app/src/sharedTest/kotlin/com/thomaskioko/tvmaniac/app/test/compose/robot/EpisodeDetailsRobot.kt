package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testing.integration.ui.TIMEOUT_MILLIS
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags

@OptIn(ExperimentalTestApi::class)
internal class EpisodeDetailsRobot(composeUi: ComposeUiTest) : BaseRobot<EpisodeDetailsRobot>(composeUi) {

    private val watchMenuButtons = SemanticsMatcher("is a watch menu button") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(EpisodeDetailsTestTags.watchMenuButton("")) == true
    }

    private val screenList = hasScrollToNodeAction() and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
        hasAnyAncestor(hasTestTag(EpisodeDetailsTestTags.SCREEN_TEST_TAG))

    fun assertEpisodeDetailsDisplayed() = apply {
        assertDisplayed(EpisodeDetailsTestTags.SCREEN_TEST_TAG)
        awaitMatcherAtLeastOne(screenList)
    }

    fun assertTitleDisplayed(title: String) = apply {
        scrollToContent(EpisodeDetailsTestTags.TITLE_TEST_TAG)
        assertTextEquals(EpisodeDetailsTestTags.TITLE_TEST_TAG, title)
    }

    fun openPicker() = apply {
        scrollToContent(EpisodeDetailsTestTags.PILL_TEST_TAG)
        click(EpisodeDetailsTestTags.PILL_TEST_TAG)
    }

    fun choosePickerSeason(seasonNumber: Long) = apply {
        click(EpisodeDetailsTestTags.PICKER_SEASON_BUTTON_TEST_TAG)
        click(EpisodeDetailsTestTags.pickerSeason(seasonNumber))
    }

    fun choosePickerEpisode(episodeId: Long) = apply {
        click(EpisodeDetailsTestTags.pickerEpisode(episodeId))
    }

    fun swipeToNextEpisode() = apply {
        scrollToContent(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG)
        composeUi.onNode(hasTestTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG))
            .performTouchInput { swipeLeft(startX = width * SWIPE_START, endX = width * SWIPE_END) }
        composeUi.waitForIdle()
    }

    fun clickCheckButton() = apply {
        scrollToContent(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG)
        click(EpisodeDetailsTestTags.CHECK_BUTTON_TEST_TAG)
    }

    fun clickWatchAgain() = apply {
        scrollToContent(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
        click(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
    }

    fun assertWatchCount(count: Int) = apply {
        awaitCondition(TIMEOUT_MILLIS) { fetchNodesSafely(watchMenuButtons, useUnmergedTree = false)?.size == count }
    }

    fun openFirstWatchMenu() = apply {
        val tag = fetchNodesSafely(watchMenuButtons, useUnmergedTree = false)
            ?.firstOrNull()
            ?.config
            ?.getOrNull(SemanticsProperties.TestTag)
            ?: error("No watch to open the menu of")
        scrollToContent(tag)
        click(tag)
    }

    fun clickRemoveFromHistory() = apply {
        click(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG)
    }

    fun confirmRemoveWatch() = apply {
        click(EpisodeDetailsTestTags.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG)
    }

    fun assertCastCardDisplayed(personId: Long) = apply {
        scrollToContent(EpisodeDetailsTestTags.castCard(personId))
        assertDisplayed(EpisodeDetailsTestTags.castCard(personId))
    }

    fun clickSeasonLink() = apply {
        scrollToContent(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)
        click(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG)
    }

    fun clickShowLink() = apply {
        click(EpisodeDetailsTestTags.SHOW_TITLE_TEST_TAG)
    }

    fun clickBackButton() = apply {
        click(EpisodeDetailsTestTags.BACK_BUTTON_TEST_TAG)
    }

    private fun scrollToContent(tag: String) {
        awaitMatcherAtLeastOne(screenList)
        val list = composeUi.onAllNodes(screenList).onFirst()
        awaitCondition(TIMEOUT_MILLIS) { runCatching { list.performScrollToNode(hasTestTag(tag)) }.isSuccess }
        composeUi.waitForIdle()
        val offset = composeUi.onNode(hasTestTag(tag)).fetchSemanticsNode().positionInRoot.y - list.fetchSemanticsNode().positionInRoot.y
        list.performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> scrollBy(0f, offset) }
        composeUi.waitForIdle()
    }

    private companion object {
        private const val SWIPE_START = 0.8f
        private const val SWIPE_END = 0.2f
    }
}
