package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ContinueTrackingEpisodeClicked
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsMarkEpisodeWatched
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesAction
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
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
class ContinueTrackingRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ShowDetailsSeasonsEpisodesAction>()

    @Test
    fun `should send the chosen item given the card is held and a menu item is tapped`() {
        showSection()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should send the chosen item given the menu button of the detailed card is tapped`() {
        showSection()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMenuButton(EPISODE_ID)).performClick()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should open the menu at the menu button given the button of the detailed card is tapped`() {
        showSection()
        val button = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMenuButton(EPISODE_ID))
        button.performClick()

        val buttonBounds = button.screenBounds()
        val menuBounds = composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).screenBounds()

        menuBounds.right shouldBe (buttonBounds.right plusOrMinus 1f)
        val gap = maxOf(menuBounds.top - buttonBounds.bottom, buttonBounds.top - menuBounds.bottom)
        gap.toDouble() shouldBeLessThan with(composeTestRule.density) { MENU_GAP.toPx() }.toDouble()
    }

    @Test
    fun `should send the chosen item given the compact card is held and a menu item is tapped`() {
        showSection(ShowDetailsCardStyle.Compact)
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should send the chosen item given the poster card is held and a menu item is tapped`() {
        showSection(ShowDetailsCardStyle.Poster)
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should open the episode given the poster card is tapped`() {
        showSection(ShowDetailsCardStyle.Poster)

        row().performClick()

        actions.shouldContainExactly(ContinueTrackingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should name the long press given a screen reader focuses the card`() {
        showSection()
        row().assert(
            SemanticsMatcher("has a long press named More") { node ->
                node.config.getOrNull(SemanticsActions.OnLongClick)?.label == "More"
            },
        )
    }

    @Test
    fun `should open the episode given the card is tapped`() {
        showSection()

        row().performClick()

        actions.shouldContainExactly(ContinueTrackingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should open the episode given the image of the compact card is tapped`() {
        showSection(ShowDetailsCardStyle.Compact)

        row().performTouchInput { click(Offset(IMAGE_X, height / 2f)) }

        actions.shouldContainExactly(ContinueTrackingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should name the tap given a screen reader focuses the card`() {
        showSection()

        row().assert(
            SemanticsMatcher("has a tap named Go to episode") { node ->
                node.config.getOrNull(SemanticsActions.OnClick)?.label == "Go to episode"
            },
        )
    }

    @Test
    fun `should mark the episode and not open it given the check button is tapped`() {
        showSection()

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID), useUnmergedTree = true)
            .performClick()

        actions.shouldContainExactly(ShowDetailsMarkEpisodeWatched(SHOW_ID, EPISODE_ID, seasonNumber = 1, episodeNumber = 2))
    }

    private fun SemanticsNodeInteraction.screenBounds(): Rect =
        fetchSemanticsNode().let { Rect(it.positionOnScreen, it.size.toSize()) }

    private fun row() = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(EPISODE_ID))

    private fun showSection(cardStyle: ShowDetailsCardStyle = ShowDetailsCardStyle.Detailed) {
        val episode = ContinueTrackingEpisodeModel(
            episodeId = EPISODE_ID,
            seasonId = 3L,
            showId = SHOW_ID,
            episodeNumber = 2,
            seasonNumber = 1,
            episodeNumberFormatted = "S01 | E02",
            episodeTitle = "Episode",
            imageUrl = null,
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                ShowDetailsSeasonEpisodesSection(
                    state = ShowDetailsSeasonsEpisodesState(continueTrackingEpisodes = persistentListOf(episode), cardStyle = cardStyle),
                    status = null,
                    onAction = actions::add,
                )
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
        const val IMAGE_X = 40f
        val MENU_GAP = 12.dp
    }
}
