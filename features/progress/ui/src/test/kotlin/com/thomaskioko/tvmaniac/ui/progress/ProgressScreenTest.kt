package com.thomaskioko.tvmaniac.ui.progress

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.testtags.progress.ProgressTestTags
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
class ProgressScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should show the whole Calendar page given the screen is restored on it`() {
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent { Progress() }
        composeTestRule.onNodeWithTag(ProgressTestTags.CALENDAR_TAB).performClick()
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeTestRule.onNodeWithTag(CALENDAR_PAGE).assertLeftPositionInRootIsEqualTo(0.dp)

        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

        composeTestRule.onNodeWithTag(CALENDAR_PAGE).assertLeftPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun `should show the whole Up Next page given its tab is tapped while the pages move to Calendar`() {
        composeTestRule.setContent { Progress() }
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag(ProgressTestTags.CALENDAR_TAB).performClick()
        composeTestRule.mainClock.advanceTimeUntil { upNextLeft() < 0.dp }
        composeTestRule.onNodeWithTag(ProgressTestTags.UPNEXT_TAB).performClick()

        composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

        composeTestRule.onNodeWithTag(UP_NEXT_PAGE).assertLeftPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun `should show one whole page given the screen is restored while the pages move`() {
        var isShown by mutableStateOf(true)
        composeTestRule.setContent {
            val stateHolder = rememberSaveableStateHolder()
            if (isShown) stateHolder.SaveableStateProvider("progress") { Progress() }
        }
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag(ProgressTestTags.UPCOMING_TAB).performClick()
        composeTestRule.mainClock.advanceTimeUntil { upNextLeft() < 0.dp }

        composeTestRule.runOnUiThread { isShown = false }
        composeTestRule.mainClock.advanceTimeUntil { composeTestRule.onAllNodesWithTag(ProgressTestTags.TAB_ROW).fetchSemanticsNodes().isEmpty() }
        composeTestRule.runOnUiThread { isShown = true }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

        composeTestRule.onNodeWithTag(UP_NEXT_PAGE).assertLeftPositionInRootIsEqualTo(0.dp)
    }

    private fun upNextLeft() = composeTestRule.onNodeWithTag(UP_NEXT_PAGE).getUnclippedBoundsInRoot().left

    @Composable
    private fun Progress() {
        val scope = rememberCoroutineScope()
        var selectedPage by remember { mutableIntStateOf(0) }
        TvManiacBackground {
            ProgressScreen(
                selectedPage = selectedPage,
                isLoading = false,
                tabs = persistentListOf("Up Next", "Upcoming", "Calendar"),
                onSelectPage = { page ->
                    scope.launch {
                        delay(PRESENTER_MILLIS)
                        selectedPage = page
                    }
                },
                upNextContent = { Box(Modifier.fillMaxSize().testTag(UP_NEXT_PAGE)) },
                calendarContent = { Box(Modifier.fillMaxSize().testTag(CALENDAR_PAGE)) },
            )
        }
    }

    private companion object {
        private const val UP_NEXT_PAGE = "up_next_page"
        private const val CALENDAR_PAGE = "calendar_page"
        private const val SETTLE_MILLIS = 2_000L
        private const val PRESENTER_MILLIS = 20L
    }
}
