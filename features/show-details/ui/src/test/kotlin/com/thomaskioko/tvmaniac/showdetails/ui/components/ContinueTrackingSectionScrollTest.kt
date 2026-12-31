package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ContinueTrackingSectionScrollTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var episodes by mutableStateOf(season(1))
    private var scrollIndex by mutableStateOf(0)

    @Test
    fun `should show the edge of the previous card given the next episode is at the margin`() {
        scrollIndex = 2
        showSection()

        card(103L).assertLeftPositionInRootIsEqualTo(16.dp)
        card(102L).getUnclippedBoundsInRoot().right.value shouldBe (8f plusOrMinus 0.5f)
    }

    @Test
    fun `should scroll to the next episode given the index moves`() {
        showSection()
        card(101L).assertLeftPositionInRootIsEqualTo(16.dp)

        scrollIndex = 1
        composeTestRule.waitForIdle()

        card(102L).assertLeftPositionInRootIsEqualTo(16.dp)
    }

    @Test
    fun `should scroll to the first card given a new season starts`() {
        scrollIndex = 4
        showSection()

        episodes = season(2)
        scrollIndex = 0
        composeTestRule.waitForIdle()

        card(201L).assertLeftPositionInRootIsEqualTo(16.dp)
    }

    @Test
    fun `should scroll to the next episode given a new season has the same index`() {
        scrollIndex = 1
        showSection()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.CONTINUE_TRACKING_LIST_TEST_TAG)
            .performScrollToIndex(4)

        episodes = season(2)
        composeTestRule.waitForIdle()

        card(202L).assertLeftPositionInRootIsEqualTo(16.dp)
    }

    @Test
    fun `should show the next episode at the margin given the first frame that shows the row`() {
        composeTestRule.mainClock.autoAdvance = false
        scrollIndex = 2

        showSection()

        card(103L).assertLeftPositionInRootIsEqualTo(16.dp)
    }

    @Test
    fun `should move the row through the places between two cards given the index moves`() {
        showSection()
        val start = card(102L).getUnclippedBoundsInRoot().left.value
        composeTestRule.mainClock.autoAdvance = false

        scrollIndex = 1
        val positions = List(SCROLL_FRAMES) {
            composeTestRule.mainClock.advanceTimeByFrame()
            card(102L).getUnclippedBoundsInRoot().left.value
        }

        positions.filter { it > 17f && it < start - 1f }.shouldNotBeEmpty()
        composeTestRule.mainClock.autoAdvance = true
        card(102L).assertLeftPositionInRootIsEqualTo(16.dp)
    }

    private fun card(episodeId: Long) = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(episodeId))

    private fun showSection() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingSection(
                    episodes = episodes,
                    scrollIndex = scrollIndex,
                    cardStyle = ShowDetailsCardStyle.Detailed,
                    cardStyleLabel = "Toggle list style",
                    onCardStyleClick = {},
                    onEpisodeClick = {},
                    onMarkWatched = {},
                    onMenuItemClick = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun season(number: Long): ImmutableList<ContinueTrackingEpisodeModel> = (1L..5L).map { episode ->
        ContinueTrackingEpisodeModel(
            episodeId = number * 100 + episode,
            seasonId = number,
            showId = 1L,
            episodeNumber = episode,
            seasonNumber = number,
            episodeNumberFormatted = "S0$number | E0$episode",
            episodeTitle = "Episode",
            imageUrl = null,
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
        )
    }.toImmutableList()

    private companion object {
        const val SCROLL_FRAMES = 30
    }
}
