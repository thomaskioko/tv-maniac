package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverShow
import com.thomaskioko.tvmaniac.discover.ui.component.HorizontalRowContent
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
class HorizontalRowContentTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var fullListTaps = 0
    private val openedShows = mutableListOf<Long>()
    private var shows by mutableStateOf(showsOf(4L, 5L, 6L, 7L, 8L))

    @Test
    fun `should show the first card given shows are added in front`() {
        showRow()

        shows = showsOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        composeTestRule.onNodeWithTag(showCard(1L)).assertIsDisplayed()
    }

    @Test
    fun `should keep the card in place given the user scrolled and shows are added in front`() {
        showRow()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        val card = composeTestRule.onNodeWithTag(showCard(6L)).assertIsDisplayed()
        val boundsBefore = card.getUnclippedBoundsInRoot()

        shows = showsOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        card.getUnclippedBoundsInRoot() shouldBe boundsBefore
    }

    @Test
    fun `should keep the card in place given the user drags the first card and shows are added in front`() {
        showRow()
        composeTestRule.onNode(hasScrollToIndexAction()).performTouchInput {
            down(center)
            moveBy(Offset(x = -100f, y = 0f))
        }
        val card = composeTestRule.onNodeWithTag(showCard(4L))
        val boundsBefore = card.getUnclippedBoundsInRoot()

        shows = showsOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)

        card.getUnclippedBoundsInRoot() shouldBe boundsBefore
    }

    @Test
    fun `should open the full list given See All is tapped`() {
        showRow()

        composeTestRule.onNodeWithTag(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_TRENDING))
            .assertTextEquals("See All")
            .performClick()

        fullListTaps shouldBe 1
    }

    @Test
    fun `should read the title and the score and the library state as one button given a show in the library`() {
        shows = listOf(
            DiscoverShow(showId = 1L, tmdbId = 1L, title = "Loki", score = 7.5, inLibrary = true),
        ).toImmutableList()
        showRow()

        composeTestRule.onNodeWithTag(showCard(1L))
            .assertContentDescriptionEquals("Loki, Score 7.5, In your library")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onAllNodesWithText("Loki").assertCountEquals(0)

        openedShows shouldBe listOf(1L, 1L)
    }

    @Test
    fun `should read the title and the start date given a show that starts soon`() {
        shows = listOf(DiscoverShow(showId = 3L, tmdbId = 3L, title = "Lanterns", date = "Jan 15")).toImmutableList()
        showRow()

        composeTestRule.onNodeWithTag(showCard(3L)).assertContentDescriptionEquals("Lanterns, Starts Jan 15")
    }

    @Test
    fun `should read only the title given a show with no score that is not in the library`() {
        shows = listOf(DiscoverShow(showId = 2L, tmdbId = 2L, title = "Andor")).toImmutableList()
        showRow()

        composeTestRule.onNodeWithTag(showCard(2L)).assertContentDescriptionEquals("Andor")
    }

    private fun showCard(showId: Long) = DiscoverTestTags.showCard(DiscoverTestTags.ROW_KEY_TRENDING, showId)

    private fun showRow() {
        composeTestRule.setContent {
            HorizontalRowContent(
                category = "Trending Today",
                rowKey = DiscoverTestTags.ROW_KEY_TRENDING,
                tvShows = shows,
                onItemClicked = { openedShows += it },
                onMoreClicked = { fullListTaps++ },
            )
        }
        composeTestRule.waitForIdle()
    }

    private fun showsOf(vararg showIds: Long): ImmutableList<DiscoverShow> = showIds.map { showId ->
        DiscoverShow(showId = showId, tmdbId = showId, title = "Show $showId")
    }.toImmutableList()
}
