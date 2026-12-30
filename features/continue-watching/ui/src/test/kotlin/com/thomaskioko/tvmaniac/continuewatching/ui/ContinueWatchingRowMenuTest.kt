package com.thomaskioko.tvmaniac.continuewatching.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingAction
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingEpisodeClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingListStyle
import com.thomaskioko.tvmaniac.continuewatching.presenter.ContinueWatchingState
import com.thomaskioko.tvmaniac.continuewatching.presenter.ShowTitleClicked
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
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
class ContinueWatchingRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ContinueWatchingAction>()

    @Test
    fun `should send the chosen item given the row is held and a menu item is tapped`() {
        showScreen()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(ContinueWatchingAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should name the long press given a screen reader focuses the row`() {
        showScreen()
        row().assert(
            SemanticsMatcher("has a long press named More") { node ->
                node.config.getOrNull(SemanticsActions.OnLongClick)?.label == "More"
            },
        )
    }

    @Test
    fun `should open the menu and not the show given the show title is held`() {
        showScreen()

        title().performTouchInput { longClick() }

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should open the episode given the row is tapped`() {
        showScreen()

        row().performClick()

        actions.shouldContainExactly(ContinueWatchingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should open the episode given the image of the row is tapped`() {
        showScreen()

        row().performTouchInput { click(Offset(IMAGE_X, height / 2f)) }

        actions.shouldContainExactly(ContinueWatchingEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should open the show given the show title is tapped`() {
        showScreen()

        title().performClick()

        actions.shouldContainExactly(ShowTitleClicked(SHOW_ID))
    }

    private fun title() = composeTestRule.onNode(hasText("Show") and hasClickAction() and hasNoTestTag)

    private val hasNoTestTag = SemanticsMatcher.keyNotDefined(SemanticsProperties.TestTag)

    private fun row() = composeTestRule.onNodeWithTag(MyShowsTestTags.showCard(SHOW_ID))

    private fun showScreen() {
        val episode = UpNextEpisodeItem(
            showId = SHOW_ID,
            showName = "Show",
            showPoster = null,
            episodeId = EPISODE_ID,
            episodeTitle = "Episode",
            episodeNumberFormatted = "S01 | E02",
            seasonId = 3L,
            seasonNumber = 1,
            episodeNumber = 2,
            runtime = null,
            stillImage = null,
            overview = "",
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        val state = ContinueWatchingState(
            isLoading = false,
            listStyle = ContinueWatchingListStyle.List,
            watchNextEpisodes = persistentListOf(episode),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueWatchingScreen(state = state, onAction = { actions.add(it) })
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
        const val IMAGE_X = 40f
    }
}
