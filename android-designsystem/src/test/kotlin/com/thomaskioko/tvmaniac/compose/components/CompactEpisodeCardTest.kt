package com.thomaskioko.tvmaniac.compose.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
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
internal class CompactEpisodeCardTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should mark the button selected given the episode is watched`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = true) } }

        composeTestRule.onNodeWithTag(BUTTON_TAG).assertIsSelected()
    }

    @Test
    fun `should not mark the button selected given the episode is not watched`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false) } }

        composeTestRule.onNodeWithTag(BUTTON_TAG).assertIsNotSelected()
    }

    @Test
    fun `should expose the button as checked to accessibility services given the episode is watched`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = true) } }

        check(markWatchedAccessibilityInfo().isChecked) { "The mark-watched button is not checked" }
    }

    @Test
    fun `should not expose the button as checked to accessibility services given the episode is not watched`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false) } }

        check(!markWatchedAccessibilityInfo().isChecked) { "The mark-watched button is checked" }
    }

    @Test
    @Config(qualifiers = "fr")
    fun `should show the French text for an unknown air date given the app is in French`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false, hasAired = false) } }

        composeTestRule.onNodeWithText("À déterminer", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun markWatchedAccessibilityInfo(): AccessibilityNodeInfo {
        val node = composeTestRule.onNodeWithTag(BUTTON_TAG).fetchSemanticsNode()
        val provider = checkNotNull((node.root as View).accessibilityNodeProvider)
        return checkNotNull(provider.createAccessibilityNodeInfo(node.id))
    }

    @Composable
    private fun Card(isWatched: Boolean, hasAired: Boolean = true) {
        CompactEpisodeCard(
            episodeId = 123L,
            episodeNumber = "S01 | E01",
            episodeTitle = "Pilot",
            imageUrl = null,
            isWatched = isWatched,
            hasAired = hasAired,
            daysUntilAir = null,
            watchedLabel = null,
            menuItems = persistentListOf(),
            testTag = "card",
            markWatchedTestTag = BUTTON_TAG,
            onClick = {},
            onMarkWatched = {},
        )
    }

    private companion object {
        const val BUTTON_TAG = "button"
    }
}
