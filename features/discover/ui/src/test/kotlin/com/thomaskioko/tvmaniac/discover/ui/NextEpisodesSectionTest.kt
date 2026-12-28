package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.discover.ui.component.NextEpisodesSection
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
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
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class NextEpisodesSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var nextEpisodes by mutableStateOf(episodesOf(4L, 5L, 6L, 7L, 8L))

    @Test
    fun `should show the first card given cards are added in front`() {
        showSection()

        nextEpisodes = episodesOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(1L)).assertIsDisplayed()
    }

    @Test
    fun `should keep the card in view given the user scrolled and cards are added in front`() {
        showSection()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2)

        nextEpisodes = episodesOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(6L)).assertIsDisplayed()
    }

    @Test
    fun `should keep the card in place given the user drags the first card and cards are added in front`() {
        showSection()
        composeTestRule.onNode(hasScrollToIndexAction()).performTouchInput {
            down(center)
            moveBy(Offset(x = -100f, y = 0f))
        }
        val card = composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(4L))
        val boundsBefore = card.getUnclippedBoundsInRoot()

        nextEpisodes = episodesOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        card.getUnclippedBoundsInRoot() shouldBe boundsBefore
    }

    private fun showSection() {
        composeTestRule.setContent {
            NextEpisodesSection(
                title = "Up Next",
                nextEpisodes = nextEpisodes,
                onEpisodeClick = {},
                onMenuItemClick = { _, _ -> },
            )
        }
        composeTestRule.waitForIdle()
    }

    private fun episodesOf(vararg showIds: Long): ImmutableList<NextEpisodeUiModel> = showIds.map { showId ->
        NextEpisodeUiModel(
            showId = showId,
            showName = "Show $showId",
            imageUrl = null,
            episodeId = showId * 10,
            episodeTitle = "Episode",
            episodeNumberFormatted = "S01E01",
            seasonId = showId * 100,
            seasonNumber = 1,
            episodeNumber = 1,
            runtime = "45 min",
            overview = "",
            isNew = false,
        )
    }.toImmutableList()
}
