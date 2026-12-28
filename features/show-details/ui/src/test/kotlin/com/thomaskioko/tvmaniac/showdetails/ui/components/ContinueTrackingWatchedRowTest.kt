package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesAction
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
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
class ContinueTrackingWatchedRowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ShowDetailsSeasonsEpisodesAction>()
    private var state by mutableStateOf(ShowDetailsSeasonsEpisodesState(continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID))))

    @Test
    fun `should send no tap and no hold given the card shows a watched label`() {
        showSection()
        val card = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(EPISODE_ID)).fetchSemanticsNode().boundsInRoot
        val button = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID))
            .fetchSemanticsNode().boundsInRoot.center
        screen().performTouchInput { click(button) }
        screen().performTouchInput { longClick(button) }
        actions.shouldHaveSize(2)
        actions.clear()

        state = state.copy(continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID).copy(watchedLabel = LABEL)))
        composeTestRule.waitForIdle()
        listOf(button, card.center).forEach { point ->
            screen().performTouchInput { click(point) }
            screen().performTouchInput { longClick(point) }
        }

        actions.shouldBeEmpty()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertIsDisplayed().assertTextEquals(LABEL)
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertDoesNotExist()
    }

    @Test
    fun `should scroll to the next episode given the marked card keeps its check`() {
        state = state.copy(
            continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID).copy(watchedLabel = LABEL), episode(NEXT_EPISODE_ID)),
        )
        showSection()

        state = state.copy(
            continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID).copy(isWatched = true), episode(NEXT_EPISODE_ID)),
            continueTrackingScrollIndex = 1,
        )

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(NEXT_EPISODE_ID)).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsSelected()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertDoesNotExist()
    }

    private fun screen() = composeTestRule.onAllNodes(isRoot()).onFirst()

    private fun showSection() {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowDetailsSeasonEpisodesSection(state = state, status = null, onAction = actions::add)
            }
        }
    }

    private fun episode(episodeId: Long) = ContinueTrackingEpisodeModel(
        episodeId = episodeId,
        seasonId = 3L,
        showId = 1L,
        episodeNumber = episodeId,
        seasonNumber = 1,
        episodeNumberFormatted = "S01 | E0$episodeId",
        episodeTitle = "Episode",
        imageUrl = null,
        isWatched = false,
        daysUntilAir = null,
        hasAired = true,
        menuItems = persistentListOf(EpisodeMenuItemModel(EpisodeMenuItem.OpenShow, "Open show", isDestructive = false, startsGroup = false)),
    )

    private companion object {
        const val EPISODE_ID = 2L
        const val NEXT_EPISODE_ID = 3L
        const val LABEL = "Watched S01E02 · Episode"
    }
}
