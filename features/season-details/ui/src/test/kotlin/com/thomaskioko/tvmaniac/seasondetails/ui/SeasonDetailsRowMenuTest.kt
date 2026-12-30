package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsAction
import com.thomaskioko.tvmaniac.seasondetails.presenter.model.EpisodeDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.ui.components.CollapsableContent
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.seasondetails.SeasonDetailsTestTags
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
class SeasonDetailsRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SeasonDetailsAction>()
    private val tappedEpisodeIds = mutableListOf<Long>()

    @Test
    fun `should send the chosen item given the row is held and a menu item is tapped`() {
        showEpisodes()
        row().performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(EpisodeMenuItem.OpenShow.name)).performClick()

        actions.shouldContainExactly(SeasonDetailsAction.EpisodeMenuItemClicked(EPISODE_ID, EpisodeMenuItem.OpenShow))
    }

    @Test
    fun `should name the long press given a screen reader focuses the row`() {
        showEpisodes()
        row().assert(
            SemanticsMatcher("has a long press named More") { node ->
                node.config.getOrNull(SemanticsActions.OnLongClick)?.label == "More"
            },
        )
    }

    @Test
    fun `should open the episode given the image of the row is tapped`() {
        showEpisodes()

        row().performTouchInput { click(Offset(IMAGE_X, height / 2f)) }

        tappedEpisodeIds.shouldContainExactly(EPISODE_ID)
    }

    private fun row() = composeTestRule.onNodeWithTag(SeasonDetailsTestTags.episodeRow(EPISODE_ID))

    private fun showEpisodes() {
        val episode = EpisodeDetailsModel(
            id = EPISODE_ID,
            seasonId = 3L,
            episodeTitle = "Episode",
            episodeNumberTitle = "E02 • Episode",
            overview = "Overview",
            imageUrl = null,
            runtime = 45,
            voteCount = 0,
            episodeNumber = 2,
            seasonNumber = 1,
            seasonEpisodeNumber = "S01 | E02",
            isWatched = false,
            daysUntilAir = null,
            hasAired = true,
            hasPreviousUnwatched = false,
            menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
        )
        composeTestRule.setContent {
            TvManiacTheme {
                CollapsableContent(
                    episodesCount = 1,
                    watchProgress = 0f,
                    episodeDetailsModelList = persistentListOf(episode),
                    collapsed = false,
                    isSeasonWatched = false,
                    onAction = { actions.add(it) },
                    onEpisodeLongPress = { tappedEpisodeIds.add(it.id) },
                )
            }
        }
    }

    private companion object {
        const val SHOW_ID = 1L
        const val EPISODE_ID = 2L
        const val IMAGE_X = 40f
    }
}
