package com.thomaskioko.tvmaniac.compose.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.booleans.shouldBeFalse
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

    @Test
    @Config(qualifiers = "fr")
    fun `should show the whole episode number given the French text for an unknown air date`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false, hasAired = false) } }

        val layouts = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText("S01 | E01", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }

        layouts.single().isLineEllipsized(0).shouldBeFalse()
    }

    @Test
    fun `should show the number with the title under the show name given a show name`() {
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false, showName = "Loki") } }

        composeTestRule.onNodeWithText("Loki", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("S01 | E01 · Pilot", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `should name the action of the check button given the episode is not watched and then watched`() {
        var isWatched by mutableStateOf(false)
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = isWatched) } }

        composeTestRule.onNodeWithTag(BUTTON_TAG).assertContentDescriptionEquals("Mark watched")

        isWatched = true

        composeTestRule.onNodeWithTag(BUTTON_TAG).assertContentDescriptionEquals("Mark unwatched")
    }

    @Test
    fun `should run the long press given a card without a menu is held`() {
        var holds = 0
        composeTestRule.setContent { TvManiacTheme { Card(isWatched = false, onLongClick = { holds++ }) } }

        composeTestRule.onNodeWithTag("card").performTouchInput { longClick() }

        holds shouldBe 1
    }

    private fun markWatchedAccessibilityInfo(): AccessibilityNodeInfo {
        val node = composeTestRule.onNodeWithTag(BUTTON_TAG).fetchSemanticsNode()
        val provider = checkNotNull((node.root as View).accessibilityNodeProvider)
        return checkNotNull(provider.createAccessibilityNodeInfo(node.id))
    }

    @Composable
    private fun Card(
        isWatched: Boolean,
        hasAired: Boolean = true,
        showName: String? = null,
        onLongClick: (() -> Unit)? = null,
    ) {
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
            showName = showName,
            onLongClick = onLongClick,
        )
    }

    private companion object {
        const val BUTTON_TAG = "button"
    }
}
