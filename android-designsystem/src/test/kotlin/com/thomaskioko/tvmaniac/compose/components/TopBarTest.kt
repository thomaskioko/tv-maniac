package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import kotlinx.coroutines.runBlocking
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
internal class TopBarTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val listState = LazyListState()

    @Test
    fun `should show the title given the part that must pass is under the bar`() {
        setContent(firstItemPassHeight = 300.dp)

        scrollBy(200.dp)
        composeTestRule.onAllNodesWithText(TITLE).assertCountEquals(0)

        scrollBy(280.dp)
        composeTestRule.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun `should wait for the whole first item given no part that must pass`() {
        setContent()

        scrollBy(500.dp)
        composeTestRule.onAllNodesWithText(TITLE).assertCountEquals(0)

        scrollBy(580.dp)
        composeTestRule.onNodeWithText(TITLE).assertIsDisplayed()
    }

    private fun setContent(firstItemPassHeight: Dp? = null) {
        composeTestRule.setContent {
            TvManiacTheme {
                Box {
                    LazyColumn(state = listState) {
                        item { Box(Modifier.height(600.dp)) }
                        item { Box(Modifier.height(2000.dp)) }
                    }
                    if (firstItemPassHeight == null) {
                        RefreshCollapsableTopAppBar(listState = listState, title = { Text(TITLE) }, onNavIconClicked = {})
                    } else {
                        RefreshCollapsableTopAppBar(
                            listState = listState,
                            title = { Text(TITLE) },
                            onNavIconClicked = {},
                            firstItemPassHeight = firstItemPassHeight,
                        )
                    }
                }
            }
        }
    }

    private fun scrollBy(offset: Dp) {
        val pixels = with(composeTestRule.density) { offset.roundToPx() }
        composeTestRule.runOnIdle { runBlocking { listState.scrollToItem(0, pixels) } }
        composeTestRule.waitForIdle()
    }

    private companion object {
        private const val TITLE = "Gravity Falls"
    }
}
