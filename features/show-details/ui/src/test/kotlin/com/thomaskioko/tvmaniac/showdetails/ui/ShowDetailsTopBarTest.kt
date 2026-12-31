package com.thomaskioko.tvmaniac.showdetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.showdetails.ui.section.ShowDetailsHeaderSection
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h914dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class ShowDetailsTopBarTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val listState = LazyListState()

    @Test
    fun `should show the title in the bar given the logo has left the screen`() {
        composeTestRule.setContent {
            TvManiacTheme {
                ShowDetailsScaffold(
                    hostState = previewHostState,
                    title = BAR_TITLE,
                    isHeaderEmpty = false,
                    listState = listState,
                    onHostAction = {},
                ) {
                    item(key = "header") { ShowDetailsHeaderSection(state = previewHeaderState, onAction = {}) }
                    item(key = "sections") { Box(Modifier.height(2000.dp)) }
                }
            }
        }
        val logoBottom = composeTestRule
            .onNodeWithTag(ShowDetailsTestTags.SHOW_DETAILS_TITLE_TEST_TAG)
            .fetchSemanticsNode()
            .boundsInRoot
            .bottom
            .toInt()

        scrollLogoBottomTo(100.dp, logoBottom)
        composeTestRule.onAllNodesWithText(BAR_TITLE).assertCountEquals(0)

        scrollLogoBottomTo(20.dp, logoBottom)
        composeTestRule.onNodeWithText(BAR_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(previewHeaderState.overview, substring = true).assertIsDisplayed()
    }

    private fun scrollLogoBottomTo(position: Dp, logoBottom: Int) {
        val pixels = logoBottom - with(composeTestRule.density) { position.roundToPx() }
        composeTestRule.runOnIdle { runBlocking { listState.scrollToItem(0, pixels) } }
        composeTestRule.waitForIdle()
    }

    private companion object {
        private const val BAR_TITLE = "Title in the bar"
    }
}
