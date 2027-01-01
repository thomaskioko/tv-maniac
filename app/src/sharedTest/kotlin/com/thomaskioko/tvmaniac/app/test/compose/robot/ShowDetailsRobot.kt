package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags

@OptIn(ExperimentalTestApi::class)
internal class ShowDetailsRobot(composeUi: ComposeUiTest) : BaseRobot<ShowDetailsRobot>(composeUi) {

    fun assertShowDetailsDisplayed() = apply {
        assertDisplayed(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
    }

    fun assertTrackButtonDisplayed() = apply {
        assertDisplayed(ShowDetailsTestTags.TRACK_BUTTON_TEST_TAG)
    }

    fun assertStopTrackingButtonDisplayed() = apply {
        assertDisplayed(ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG)
    }

    fun clickStopTrackingButton() = apply {
        scrollToListTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG,
        )
        click(ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG)
    }

    fun assertWatchProvidersAboveEpisodes() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG,
        )
        composeUi.onNode(hasTestTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG))
            .performScrollToKey("providers")
        awaitTagOnce(ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG)

        val providers = composeUi.onNode(hasTestTag(ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG)).fetchSemanticsNode()
        val episodes = composeUi.onNode(hasTestTag(ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG)).fetchSemanticsNode()
        check(providers.positionInRoot.y < episodes.positionInRoot.y) { "Where to Watch is below the episodes" }
    }

    fun assertWatchProviderDisplayed(name: String, offers: String) = apply {
        composeUi.onNode(hasTestTag(ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG))
            .performScrollToNode(hasText(name))
        awaitMatcherAtLeastOne(matcher = hasText(name) and hasText(offers))
    }

    fun assertWatchProviderDoesNotExist(name: String) = apply {
        val row = composeUi.onNode(hasTestTag(ShowDetailsTestTags.WATCH_PROVIDERS_SECTION_TEST_TAG)).assertExists()
        val error = runCatching { row.performScrollToNode(hasText(name)) }.exceptionOrNull()
        check(error is AssertionError && error.message.orEmpty().contains("No node found that matches")) { "$name has a card: $error" }
    }

    fun assertEpisodesWatchedCount(watchedCount: Int) = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG,
        )
        val progressText = Regex("^$watchedCount of \\d+ episodes? watched$")
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG) and
                hasAnyDescendant(
                    SemanticsMatcher("shows $watchedCount episodes watched") { node ->
                        node.config.getOrNull(SemanticsProperties.Text)?.any { progressText.matches(it.text) } == true
                    },
                ),
        )
    }

    fun assertSeasonChipDisplayed(seasonNumber: Long) = apply {
        val tag = ShowDetailsTestTags.seasonChip(seasonNumber)
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG,
        )
        waitForIdle()
        scrollToListTag(
            listTag = ShowDetailsTestTags.WATCH_PROGRESS_LIST_TEST_TAG,
            itemTag = tag,
        )
        assertExists(tag)
    }

    fun clickTrackButton() = apply {
        click(ShowDetailsTestTags.TRACK_BUTTON_TEST_TAG)
    }

    fun clickContinueTrackingMarkWatched(episodeId: Long) = apply {
        val tag = ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId)
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG,
        )
        waitForIdle()
        scrollToListTag(
            listTag = ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG,
            itemTag = tag,
        )
        click(tag)
    }

    fun clickContinueTrackingCard(episodeId: Long) = apply {
        assertContinueTrackingEpisodeDisplayed(episodeId)
        click(ShowDetailsTestTags.continueTrackingCard(episodeId))
    }

    fun assertContinueTrackingEpisodeDisplayed(episodeId: Long) = apply {
        val tag = ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId)
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG,
        )
        waitForIdle()
        scrollToListTag(
            listTag = ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG,
            itemTag = tag,
        )
        assertExists(tag)
    }

    fun clickContinueTrackingCardStyle() = apply {
        click(ShowDetailsTestTags.CONTINUE_TRACKING_CARD_STYLE_BUTTON_TEST_TAG)
        waitForIdle()
    }

    fun clickContinueTrackingMenuButton(episodeId: Long) = apply {
        click(ShowDetailsTestTags.continueTrackingMenuButton(episodeId))
    }

    fun assertContinueTrackingDetailedCard(episodeId: Long) = apply {
        assertExists(ShowDetailsTestTags.continueTrackingMenuButton(episodeId))
        assertExists(ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId))
    }

    fun assertContinueTrackingCompactCard(episodeId: Long) = apply {
        assertDoesNotExist(ShowDetailsTestTags.continueTrackingMenuButton(episodeId))
        assertExists(ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId))
    }

    fun scrollBackToContinueTracking() = apply {
        scrollToListTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG,
        )
    }

    fun assertContinueTrackingPosterCard(episodeId: Long) = apply {
        assertExists(ShowDetailsTestTags.continueTrackingCard(episodeId))
        assertDoesNotExist(ShowDetailsTestTags.continueTrackingMenuButton(episodeId))
        assertDoesNotExist(ShowDetailsTestTags.continueTrackingMarkWatchedButton(episodeId))
    }

    fun assertContinueTrackingCardAtStart(episodeId: Long) = apply {
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(ShowDetailsTestTags.continueTrackingCard(episodeId)) and
                SemanticsMatcher("starts at the left margin") { node ->
                    val left = with(node.layoutInfo.density) { node.positionInRoot.x.toDp() }
                    left in 15.dp..17.dp
                },
        )
    }

    fun clickAddToListButton() = apply {
        val tag = ShowDetailsTestTags.ADD_TO_LIST_BUTTON_TEST_TAG
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = tag,
        )
        click(tag)
    }

    fun clickMoreButton() = apply {
        val tag = ShowDetailsTestTags.MORE_BUTTON_TEST_TAG
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = tag,
        )
        click(tag)
        waitForIdle()
    }

    fun clickRateButton() = apply {
        clickMoreButton()
        click(ShowDetailsTestTags.RATE_BUTTON_TEST_TAG)
    }

    fun clickWatchAgain() = apply {
        clickMoreButton()
        click(ShowDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
        waitForIdle()
    }

    fun confirmWatchAgain() = apply {
        click(ShowDetailsTestTags.WATCH_AGAIN_CONFIRM_TEST_TAG)
        waitForIdle()
    }

    fun clickMarkShowWatched() = apply {
        clickMoreButton()
        click(ShowDetailsTestTags.MARK_SHOW_WATCHED_BUTTON_TEST_TAG)
        waitForIdle()
    }

    fun confirmMarkShowWatched() = apply {
        click(ShowDetailsTestTags.MARK_SHOW_WATCHED_CONFIRM_TEST_TAG)
        waitForIdle()
    }

    fun assertMarkShowWatchedDoesNotExist() = apply {
        clickMoreButton()
        assertDoesNotExist(ShowDetailsTestTags.MARK_SHOW_WATCHED_BUTTON_TEST_TAG)
    }

    fun assertWatchAgainDoesNotExist() = apply {
        clickMoreButton()
        assertDoesNotExist(ShowDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
    }

    fun clickSeasonChip(seasonNumber: Long): SeasonDetailsRobot {
        val tag = ShowDetailsTestTags.seasonChip(seasonNumber)
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.WATCH_PROGRESS_SECTION_TEST_TAG,
        )
        waitForIdle()
        scrollToListTag(
            listTag = ShowDetailsTestTags.WATCH_PROGRESS_LIST_TEST_TAG,
            itemTag = tag,
        )
        click(tag)
        return SeasonDetailsRobot(composeUi)
    }

    fun clickBackButton() = apply {
        click(ShowDetailsTestTags.BACK_BUTTON_TEST_TAG, useUnmergedTree = true)
    }

    fun assertErrorStateDisplayed() = apply {
        assertDisplayed(ShowDetailsTestTags.ERROR_RETRY_BUTTON_TEST_TAG)
    }

    fun clickRetryButton() = apply {
        click(ShowDetailsTestTags.ERROR_RETRY_BUTTON_TEST_TAG)
    }

    fun clickRefreshButton() = apply {
        clickWithTouch(ShowDetailsTestTags.REFRESH_BUTTON_TEST_TAG, useUnmergedTree = true)
    }

    fun assertCastListDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CAST_LIST_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.CAST_LIST_TEST_TAG)
    }

    fun clickCastMember(name: String) = apply {
        assertCastListDisplayed()
        clickText(name)
    }

    fun assertCrewChipDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG)
    }

    fun clickCrewChip() = apply {
        assertCrewChipDisplayed()
        click(ShowDetailsTestTags.CREW_TAB_CHIP_TEST_TAG)
        waitForIdle()
    }

    fun clickCastListStyleButton() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG,
        )
        click(ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG)
        waitForIdle()
    }

    fun assertCastListStyleButtonDoesNotExist() = apply {
        assertDoesNotExist(ShowDetailsTestTags.CAST_LIST_STYLE_BUTTON_TEST_TAG)
    }

    fun clickCastSeeAllButton() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CAST_SEE_ALL_BUTTON_TEST_TAG,
        )
        click(ShowDetailsTestTags.CAST_SEE_ALL_BUTTON_TEST_TAG)
        waitForIdle()
    }

    fun assertShowTitleDisplayed(title: String) = apply {
        awaitMatcherAtLeastOne(hasTestTag(ShowDetailsTestTags.SHOW_DETAILS_TITLE_TEST_TAG) and hasContentDescription(title))
    }

    fun assertCrewMemberDisplayed(name: String) = apply {
        assertTextDisplayed(name, substring = false)
    }

    fun assertTrailersListDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.TRAILERS_LIST_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.TRAILERS_LIST_TEST_TAG)
    }

    fun assertSimilarShowsListDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.SIMILAR_SHOWS_LIST_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.SIMILAR_SHOWS_LIST_TEST_TAG)
    }

    fun assertSimilarShowDisplayed(title: String) = apply {
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(ShowDetailsTestTags.SIMILAR_SHOWS_LIST_TEST_TAG) and hasAnyDescendant(hasText(title)),
        )
    }

    fun assertRecommendedShowsListDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.RECOMMENDED_SHOWS_LIST_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.RECOMMENDED_SHOWS_LIST_TEST_TAG)
    }

    fun assertRecommendedShowDisplayed(title: String) = apply {
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(ShowDetailsTestTags.RECOMMENDED_SHOWS_LIST_TEST_TAG) and hasAnyDescendant(hasText(title)),
        )
    }

    fun assertRecommendedShowDoesNotExist(title: String) = apply {
        composeUi.onNode(
            hasTestTag(ShowDetailsTestTags.RECOMMENDED_SHOWS_LIST_TEST_TAG) and hasAnyDescendant(hasText(title)),
        ).assertDoesNotExist()
    }

    fun assertContinueTrackingSectionDisplayed() = apply {
        scrollDownUntilTag(
            listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG,
            itemTag = ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG,
        )
        assertDisplayed(ShowDetailsTestTags.CONTINUE_TRACKING_SECTION_TEST_TAG)
    }
}
