package com.thomaskioko.tvmaniac.discover.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverEpisodeCheckClicked
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverEpisodeCheckLongPressed
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverEpisodeLongPressed
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextAction
import com.thomaskioko.tvmaniac.discover.presenter.upnext.DiscoverUpNextState
import com.thomaskioko.tvmaniac.discover.presenter.upnext.UpNextMoreClicked
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverUpNextSection
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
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
class DiscoverUpNextSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<DiscoverUpNextAction>()
    private var state by mutableStateOf(DiscoverUpNextState(nextEpisodes = persistentListOf(episode())))

    @Test
    fun `should send the check tap and the check hold given a detailed card`() {
        showSection()

        check().performClick()
        check().performTouchInput { longClick() }

        actions.shouldContainExactly(DiscoverEpisodeCheckClicked(EPISODE_ID), DiscoverEpisodeCheckLongPressed(EPISODE_ID))
    }

    @Test
    fun `should send the check tap and the check hold given a compact card`() {
        state = state.copy(cardStyle = DiscoverCardStyle.Compact)
        showSection()

        check().performClick()
        check().performTouchInput { longClick() }

        actions.shouldContainExactly(DiscoverEpisodeCheckClicked(EPISODE_ID), DiscoverEpisodeCheckLongPressed(EPISODE_ID))
    }

    @Test
    fun `should open the episode sheet given the menu button of a detailed card is tapped`() {
        showSection()

        composeTestRule.onNodeWithTag(DiscoverTestTags.upNextMenuButton(EPISODE_ID)).performClick()

        actions.shouldContainExactly(DiscoverEpisodeLongPressed(EPISODE_ID))
    }

    @Test
    fun `should open the episode sheet given a compact card is held`() {
        state = state.copy(cardStyle = DiscoverCardStyle.Compact)
        showSection()

        card().performTouchInput { longClick() }

        actions.shouldContainExactly(DiscoverEpisodeLongPressed(EPISODE_ID))
    }

    @Test
    fun `should show no check button given the poster style`() {
        state = state.copy(cardStyle = DiscoverCardStyle.Poster)
        showSection()

        card().assertIsDisplayed()
        check().assertDoesNotExist()
        composeTestRule.onNodeWithTag(DiscoverTestTags.upNextMenuButton(EPISODE_ID)).assertDoesNotExist()
    }

    @Test
    fun `should show the show name with the number and title given a compact card`() {
        state = state.copy(cardStyle = DiscoverCardStyle.Compact)
        showSection()

        composeTestRule.onNodeWithText("Loki", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("S1E2 · Pilot", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should open the full list given See All is tapped`() {
        showSection()

        composeTestRule.onNodeWithTag(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT))
            .assertTextEquals("See All")
            .performClick()

        actions.shouldContainExactly(UpNextMoreClicked)
    }

    @Test
    fun `should show See All as the only button of the header given any card style`() {
        showSection()

        DiscoverCardStyle.entries.forEach { style ->
            state = state.copy(cardStyle = style)

            composeTestRule.onAllNodes(hasClickAction() and !isCard and !hasAnyAncestor(isCard))
                .assertCountEquals(1)
                .onFirst()
                .assert(hasTestTag(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT)))
        }
    }

    @Test
    fun `should ignore a check tap given the episode is saving`() {
        state = state.copy(updatingEpisodeIds = persistentSetOf(EPISODE_ID))
        showSection()

        check().performClick()

        actions.shouldBeEmpty()
    }

    @Test
    fun `should cover the card in green given the episode is marked in each style`() {
        state = state.copy(nextEpisodes = persistentListOf(episode(watchedLabel = "Watched S1E2 · Pilot")))
        showSection()

        DiscoverCardStyle.entries.forEach { style ->
            state = state.copy(cardStyle = style)

            composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "w720dp-h1280dp")
    fun `should give the detailed cards one height given a date takes a second line on one card`() {
        state = state.copy(
            nextEpisodes = persistentListOf(
                episode(),
                episode(showId = 2L, episodeId = 3L, airDate = "Wednesday, September 28, 2024"),
            ),
        )
        showSection(fontScale = 2f)

        val first = card().getUnclippedBoundsInRoot()
        val second = composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(2L)).getUnclippedBoundsInRoot()

        first.height shouldBe second.height
    }

    @Test
    @Config(qualifiers = "w720dp-h1280dp")
    fun `should make the detailed cards lower given the tallest card is scrolled away`() {
        val episodes = (2L..6L).map { episode(showId = it, episodeId = it + 1) }
        state = state.copy(
            nextEpisodes = (listOf(episode(airDate = "Wednesday, September 28, 2024")) + episodes).toImmutableList(),
        )
        showSection(fontScale = 2f)
        val tallest = card().getUnclippedBoundsInRoot().height

        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(5)

        composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(6L)).getUnclippedBoundsInRoot().height shouldBeLessThan tallest
    }

    private val isCard = hasTestTag(DiscoverTestTags.upNextCard(SHOW_ID))

    private fun card() = composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCard(SHOW_ID))

    private fun check() = composeTestRule.onNodeWithTag(DiscoverTestTags.upNextCheckButton(EPISODE_ID), useUnmergedTree = true)

    private fun showSection(fontScale: Float = 1f) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TvManiacTheme {
                    DiscoverUpNextSection(state = state, title = "Up Next", onAction = { actions.add(it) })
                }
            }
        }
    }

    private fun episode(
        showId: Long = SHOW_ID,
        episodeId: Long = EPISODE_ID,
        airDate: String? = null,
        watchedLabel: String? = null,
    ) = NextEpisodeUiModel(
        showId = showId,
        showName = "Loki",
        imageUrl = null,
        episodeId = episodeId,
        episodeTitle = "Pilot",
        episodeNumberFormatted = "S1E2",
        seasonId = 3L,
        seasonNumber = 1,
        episodeNumber = 2,
        runtime = "45m",
        overview = "Overview",
        isNew = false,
        airDate = airDate,
        watchedLabel = watchedLabel,
    )

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
    }
}
