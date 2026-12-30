package com.thomaskioko.tvmaniac.showdetails.ui.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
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
class ContinueTrackingCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should mark the button selected given the episode is watched`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = true), onMarkWatched = {}, onMenuItemClick = {})
            }
        }

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsSelected()
    }

    @Test
    fun `should not mark the button selected given the episode is not watched`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = false), onMarkWatched = {}, onMenuItemClick = {})
            }
        }

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsNotSelected()
    }

    @Test
    fun `should expose the button as checked to accessibility services given the episode is watched`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = true), onMarkWatched = {}, onMenuItemClick = {})
            }
        }

        check(markWatchedAccessibilityInfo().isChecked) { "The mark-watched button is not checked" }
    }

    @Test
    fun `should not expose the button as checked to accessibility services given the episode is not watched`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = false), onMarkWatched = {}, onMenuItemClick = {})
            }
        }

        check(!markWatchedAccessibilityInfo().isChecked) { "The mark-watched button is checked" }
    }

    @Test
    @Config(qualifiers = "fr")
    fun `should show the French text for an unknown air date given the app is in French`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = false).copy(hasAired = false), onMarkWatched = {}, onMenuItemClick = {})
            }
        }

        composeTestRule.onNodeWithText("À déterminer", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should show a spinner on a disabled button given a save has no pending mark`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ContinueTrackingCard(episode = episode(isWatched = false), onMarkWatched = {}, onMenuItemClick = {}, isUpdating = true)
            }
        }

        composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).assertIsNotEnabled()
        composeTestRule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(1)
    }

    private fun markWatchedAccessibilityInfo(): AccessibilityNodeInfo {
        val node = composeTestRule.onNodeWithTag(ShowDetailsTestTags.continueTrackingMarkWatchedButton(EPISODE_ID)).fetchSemanticsNode()
        val provider = checkNotNull((node.root as View).accessibilityNodeProvider)
        return checkNotNull(provider.createAccessibilityNodeInfo(node.id))
    }

    private fun episode(isWatched: Boolean) = ContinueTrackingEpisodeModel(
        episodeId = EPISODE_ID,
        seasonId = 1L,
        showId = 1L,
        episodeNumber = 1,
        seasonNumber = 1,
        episodeNumberFormatted = "S01 | E01",
        episodeTitle = "Pilot",
        imageUrl = null,
        isWatched = isWatched,
        daysUntilAir = null,
        hasAired = true,
    )

    private companion object {
        const val EPISODE_ID = 123L
    }
}
