package com.thomaskioko.tvmaniac.ui.upnext

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presentation.upnext.MarkWatchedLongPressed
import com.thomaskioko.tvmaniac.presentation.upnext.OpenShow
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextAction
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextEpisodeClicked
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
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
class UpNextRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<UpNextAction>()
    private var episodeId by mutableLongStateOf(EPISODE_ID)

    @Test
    fun `should send the chosen item given the row is held and a menu item is tapped`() {
        showScreen()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(UpNextAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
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
    fun `should open the date sheet and not the menu given the check button is held`() {
        showScreen()

        composeTestRule.onNodeWithTag(UpNextTestTags.watchedButton(SHOW_ID)).performTouchInput { longClick() }

        actions.shouldContainExactly(MarkWatchedLongPressed(SHOW_ID, EPISODE_ID, seasonNumber = 1, episodeNumber = 2))
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
    }

    @Test
    fun `should open the menu and not the show given the show title is held`() {
        showScreen()

        row().performTouchInput { longClick(titlePoint()) }

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
        actions.shouldBeEmpty()
    }

    @Test
    fun `should open the episode given the row is tapped`() {
        showScreen()

        row().performClick()

        actions.shouldContainExactly(UpNextEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should open the show given the show title is tapped`() {
        showScreen()

        row().performTouchInput { click(titlePoint()) }

        actions.shouldContainExactly(OpenShow(SHOW_ID))
    }

    @Test
    fun `should open the episode given the poster is tapped`() {
        showScreen()

        row().performTouchInput { click(posterPoint()) }

        actions.shouldContainExactly(UpNextEpisodeClicked(EPISODE_ID))
    }

    @Test
    fun `should give a screen reader the whole row and the check button`() {
        showScreen()

        row().assertContentDescriptionEquals(DESCRIPTION)
        row().onChildren().assertCountEquals(1)
        row().onChild().assert(hasTestTag(UpNextTestTags.watchedButton(SHOW_ID))).assertContentDescriptionEquals("Mark watched")
    }

    @Test
    fun `should close the menu given the row moves to the next episode`() {
        showScreen()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()

        episodeId = NEXT_EPISODE_ID

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()
        actions.shouldContainExactly(UpNextAction.EpisodeMenuItemClicked(NEXT_EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    private fun row() = composeTestRule.onNodeWithTag(UpNextTestTags.episodeRow(SHOW_ID))

    private fun showScreen() {
        val episode = UpNextEpisodeUiModel(
            showId = SHOW_ID,
            showName = "Show",
            imageUrl = null,
            showStatus = null,
            showYear = null,
            episodeId = EPISODE_ID,
            episodeName = "Episode",
            seasonId = 3L,
            seasonNumber = 1,
            episodeNumber = 2,
            runtime = 45,
            overview = null,
            firstAired = null,
            seasonCount = 1,
            episodeCount = 10,
            watchedCount = 1,
            totalCount = 10,
            formattedEpisodeNumber = "S01E02",
            remainingEpisodes = 8,
            formattedRuntime = null,
            contentDescription = DESCRIPTION,
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                UpNextScreen(
                    state = UpNextState(isLoading = false, episodes = persistentListOf(episode.copy(episodeId = episodeId))),
                    onAction = { actions.add(it) },
                )
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
        const val DESCRIPTION = "Show, S01E02, Episode, 2 of 10 episodes watched, 6 hours left"
        const val NEXT_EPISODE_ID = 4L
    }
}
