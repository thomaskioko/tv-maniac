package com.thomaskioko.tvmaniac.showdetails.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadge
import com.thomaskioko.tvmaniac.presenter.showdetails.model.EpisodeCardBadgeType
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsEpisodeWatchedLongPressed
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsMarkEpisodeWatched
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesAction
import com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes.ShowDetailsSeasonsEpisodesState
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsSeasonEpisodesSection
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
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
    private var state by mutableStateOf(
        ShowDetailsSeasonsEpisodesState(
            continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID)),
            cardStyle = ShowDetailsCardStyle.Compact,
        ),
    )

    @Test
    fun `should send a tap and a hold of the check button given the card is not marked`() {
        showSection()
        val button = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID))

        button.performClick()
        button.performTouchInput { longClick() }

        actions.shouldContainExactly(
            ShowDetailsMarkEpisodeWatched(showId = 1L, episodeId = EPISODE_ID, seasonNumber = 1, episodeNumber = EPISODE_ID),
            ShowDetailsEpisodeWatchedLongPressed(showId = 1L, episodeId = EPISODE_ID, seasonNumber = 1, episodeNumber = EPISODE_ID),
        )
    }

    @Test
    fun `should cover the card with the watched row given the mark is still saving`() {
        state = state.copy(continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID), episode(NEXT_EPISODE_ID)))
        showSection()

        state = state.copy(
            continueTrackingEpisodes = persistentListOf(markedEpisode(EPISODE_ID), episode(NEXT_EPISODE_ID)),
            updatingEpisodeIds = persistentSetOf(EPISODE_ID),
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID))
            .assertIsDisplayed()
            .assertLeftPositionInRootIsEqualTo(16.dp)
        composeTestRule.onNodeWithText(WATCHED_LABEL, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(NEXT_EPISODE_ID)).assertDoesNotExist()
        composeTestRule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `should scroll to the next episode given the marked card keeps its check`() {
        state = state.copy(
            continueTrackingEpisodes = persistentListOf(markedEpisode(EPISODE_ID), episode(NEXT_EPISODE_ID)),
        )
        showSection()

        state = state.copy(
            continueTrackingEpisodes = persistentListOf(episode(EPISODE_ID).copy(isWatched = true), episode(NEXT_EPISODE_ID)),
            continueTrackingScrollIndex = 1,
        )

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingCard(NEXT_EPISODE_ID)).assertLeftPositionInRootIsEqualTo(16.dp)
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsSelected()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertDoesNotExist()
    }

    @Test
    fun `should open no menu given a marked card is tapped and held`() {
        state = state.copy(continueTrackingEpisodes = persistentListOf(markedEpisode(EPISODE_ID)))
        showSection()

        listOf(0.2f, 0.5f, 0.9f).forEach { x ->
            composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).performTouchInput {
                click(percentOffset(x, 0.5f))
                longClick(percentOffset(x, 0.5f))
            }
            composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        }
        actions.shouldBeEmpty()
    }

    @Test
    fun `should show the watched badge and a filled check without a green cover given a marked detailed card`() {
        state = state.copy(
            continueTrackingEpisodes = persistentListOf(markedEpisode(EPISODE_ID).copy(watchedLabel = null)),
            updatingEpisodeIds = persistentSetOf(EPISODE_ID),
            cardStyle = ShowDetailsCardStyle.Detailed,
        )
        showSection()

        composeTestRule.onNodeWithText("WATCHED", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsSelected()
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMenuButton(EPISODE_ID)).assertIsNotEnabled()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertDoesNotExist()
        composeTestRule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `should show a check mark without a green cover given a marked poster card`() {
        state = state.copy(
            continueTrackingEpisodes = persistentListOf(markedEpisode(EPISODE_ID).copy(watchedLabel = null)),
            updatingEpisodeIds = persistentSetOf(EPISODE_ID),
            cardStyle = ShowDetailsCardStyle.Poster,
        )
        showSection()

        composeTestRule.onNodeWithContentDescription("Watched", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.watchedRow(EPISODE_ID)).assertDoesNotExist()
    }

    @Test
    fun `should show a spinner on a disabled button given a save has no pending mark`() {
        showSection()

        listOf(ShowDetailsCardStyle.Compact, ShowDetailsCardStyle.Detailed).forEach { style ->
            state = state.copy(updatingEpisodeIds = persistentSetOf(EPISODE_ID), cardStyle = style)
            assertSpinnerOnDisabledButton()
        }
    }

    private fun assertSpinnerOnDisabledButton() {
        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsNotEnabled()
        composeTestRule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(1)
    }

    private fun showSection() {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowDetailsSeasonEpisodesSection(state = state, status = null, onAction = actions::add)
            }
        }
    }

    private fun markedEpisode(episodeId: Long) = episode(episodeId).copy(
        isWatched = true,
        isMarkPending = true,
        watchedLabel = WATCHED_LABEL,
        badge = EpisodeCardBadge(EpisodeCardBadgeType.WATCHED, "Watched"),
        menuItems = persistentListOf(),
    )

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
        const val WATCHED_LABEL = "Watched S01E02 · Episode"
    }
}
