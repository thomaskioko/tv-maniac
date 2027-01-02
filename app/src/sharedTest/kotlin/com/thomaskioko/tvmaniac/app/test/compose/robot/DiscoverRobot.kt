package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testing.integration.ui.TIMEOUT_MILLIS
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags

@OptIn(ExperimentalTestApi::class)
internal class DiscoverRobot(composeUi: ComposeUiTest) : BaseRobot<DiscoverRobot>(composeUi) {

    private val upNextRow = hasScrollToNodeAction() and hasAnyAncestor(hasTestTag(DiscoverTestTags.UP_NEXT_SECTION_TEST_TAG))

    fun assertDiscoverScreenDisplayed() = apply {
        assertDisplayed(DiscoverTestTags.SCREEN_TEST_TAG)
    }

    fun assertLoadingIndicatorDisplayed() = apply {
        assertDisplayed(DiscoverTestTags.PROGRESS_INDICATOR)
    }

    fun assertLoadingIndicatorDoesNotExist() = apply {
        assertDoesNotExist(DiscoverTestTags.PROGRESS_INDICATOR)
    }

    fun assertShowCardDisplayed(traktId: Long) = apply {
        val rowTag = DiscoverTestTags.ROW_KEY_TRENDING
        val cardTag = DiscoverTestTags.showCard(rowTag, traktId)

        assertFeaturedPagerDisplayed()
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, cardTag)
        assertDisplayed(cardTag)
    }

    fun assertUpcomingShowDisplayed(showId: Long) = apply {
        val cardTag = DiscoverTestTags.showCard(DiscoverTestTags.ROW_KEY_UPCOMING, showId)

        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, cardTag)
        scrollTo(DiscoverTestTags.ROW_KEY_UPCOMING)
        assertDisplayed(cardTag)
    }

    fun assertUpcomingShowStartDateDisplayed(showId: Long) = apply {
        val card = hasTestTag(DiscoverTestTags.showCard(DiscoverTestTags.ROW_KEY_UPCOMING, showId))
        val startDate = SemanticsMatcher("speaks a start date") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { START_DATE in it }
        }
        awaitMatcherAtLeastOne(card and startDate)
    }

    fun assertUpNextCardDisplayed(traktId: Long) = apply {
        val cardTag = DiscoverTestTags.upNextCard(traktId)

        assertFeaturedPagerDisplayed()
        scrollToUpNextCard(cardTag)
        assertDisplayed(cardTag)
    }

    fun assertUpNextCardDoesNotExist(traktId: Long) = apply {
        val cardTag = DiscoverTestTags.upNextCard(traktId)

        awaitCondition(TIMEOUT_MILLIS) { !upNextRowHasCard(cardTag) }
    }

    fun assertUpNextCardAtStart(showId: Long, episodeId: Long) = apply {
        val cardTag = DiscoverTestTags.upNextCard(showId)

        scrollToUpNextCard(cardTag)
        awaitMatcherAtLeastOne(
            matcher = hasTestTag(cardTag) and
                hasAnyDescendant(hasTestTag(DiscoverTestTags.upNextCheckButton(episodeId))) and
                SemanticsMatcher("starts at the left margin") { node ->
                    val left = with(node.layoutInfo.density) { node.positionInRoot.x.toDp() }
                    left in 15.dp..17.dp
                },
            useUnmergedTree = true,
        )
    }

    fun clickUpNextCheck(episodeId: Long) = apply {
        click(DiscoverTestTags.upNextCheckButton(episodeId))
    }

    fun assertUpNextCompactCard(episodeId: Long) = apply {
        assertExists(DiscoverTestTags.upNextCheckButton(episodeId))
        assertDoesNotExist(DiscoverTestTags.upNextMenuButton(episodeId))
    }

    fun scrollToFeaturedPager() = apply {
        awaitTagOnce(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
        composeUi.onNode(hasTestTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG))
            .performScrollToNode(hasTestTag(DiscoverTestTags.FEATURED_PAGER_TEST_TAG))
        waitForIdle()
    }

    fun assertFeaturedPagerDisplayed() = apply {
        assertDisplayed(DiscoverTestTags.FEATURED_PAGER_TEST_TAG)
    }

    fun assertFeaturedShowDisplayed(traktId: Long) = apply {
        assertDisplayed(DiscoverTestTags.featuredShowItem(traktId))
    }

    fun assertFeaturedShowTitleDisplayed(traktId: Long, title: String) = apply {
        awaitMatcherAtLeastOne(
            hasContentDescription(title) and hasAnyAncestor(hasTestTag(DiscoverTestTags.featuredShowItem(traktId))),
        )
    }

    fun swipeFeaturedPagerLeft() = apply {
        swipeLeft(DiscoverTestTags.FEATURED_PAGER_TEST_TAG)
        waitForIdle()
    }

    fun swipeFeaturedPagerRight() = apply {
        swipeRight(DiscoverTestTags.FEATURED_PAGER_TEST_TAG)
        waitForIdle()
    }

    fun clickFeaturedShow(traktId: Long): ShowDetailsRobot {
        val tag = DiscoverTestTags.featuredShowItem(traktId)
        click(tag)
        return ShowDetailsRobot(composeUi)
    }

    fun clickShowCard(traktId: Long): ShowDetailsRobot {
        val rowTag = DiscoverTestTags.ROW_KEY_TRENDING
        val cardTag = DiscoverTestTags.showCard(rowTag, traktId)

        waitForIdle()
        // Use swipe-based scroll down for better reliability
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, cardTag)

        // Now click the card (will wait for it to be visible/composed)
        click(cardTag)
        return ShowDetailsRobot(composeUi)
    }

    fun navigateToSearchTab(): SearchRobot {
        click(DiscoverTestTags.SEARCH_BUTTON_TEST_TAG)
        return SearchRobot(composeUi)
    }

    fun clickUpNextCard(traktId: Long): EpisodeDetailsRobot {
        val cardTag = DiscoverTestTags.upNextCard(traktId)

        scrollToUpNextCard(cardTag)
        click(cardTag)
        return EpisodeDetailsRobot(composeUi)
    }

    fun clickUpNextMore(): UpNextRobot {
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT))
        click(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT))
        return UpNextRobot(composeUi)
    }

    fun clickStartWatchingMore(): MoreShowsRobot {
        scrollDownUntilTag(
            DiscoverTestTags.DISCOVER_LIST_TEST_TAG,
            DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_START_WATCHING),
        )
        click(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_START_WATCHING))
        return MoreShowsRobot(composeUi)
    }

    fun clickTrendingMore(): SectionBrowseRobot {
        val seeAll = DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_TRENDING)
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, seeAll)
        click(seeAll)
        return SectionBrowseRobot(composeUi)
    }

    fun clickUpcomingMore(): SectionBrowseRobot {
        val seeAll = DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UPCOMING)
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, seeAll)
        click(seeAll)
        return SectionBrowseRobot(composeUi)
    }

    fun assertErrorStateDisplayed() = apply {
        assertDisplayed(DiscoverTestTags.ERROR_RETRY_BUTTON_TEST_TAG)
    }

    fun clickRetryButton() = apply {
        click(DiscoverTestTags.ERROR_RETRY_BUTTON_TEST_TAG)
    }

    private fun scrollToUpNextCard(cardTag: String) {
        scrollDownUntilTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG, DiscoverTestTags.UP_NEXT_SECTION_TEST_TAG)
        awaitCondition(TIMEOUT_MILLIS) { upNextRowHasCard(cardTag) }
    }

    private fun upNextRowHasCard(cardTag: String): Boolean {
        if (fetchNodesSafely(matcher = upNextRow, useUnmergedTree = false).isNullOrEmpty()) return false
        return runCatching { composeUi.onNode(upNextRow).performScrollToNode(hasTestTag(cardTag)) }.isSuccess
    }

    private companion object {
        private val START_DATE = Regex("Starts [A-Z][a-z]{2} \\d{1,2}(,|$)")
    }
}
