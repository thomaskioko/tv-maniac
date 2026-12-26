package com.thomaskioko.tvmaniac.compose.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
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
internal class WatchedRowOverlayTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()
    private var watchedLabel by mutableStateOf<String?>(null)

    @Test
    fun `should show the label and hide the row from a screen reader given a label`() {
        watchedLabel = LABEL
        showRow()

        overlay().assertIsDisplayed().assertTextEquals(LABEL)
        composeTestRule.onNodeWithTag(ROW).assertDoesNotExist()
    }

    @Test
    fun `should show the row and no label given no label`() {
        showRow()

        composeTestRule.onNodeWithTag(ROW).assertIsDisplayed()
        overlay().assertDoesNotExist()
    }

    @Test
    fun `should send no tap and no hold given the row has a label`() {
        showRow()
        val rowCenter = composeTestRule.onNodeWithTag(ROW).fetchSemanticsNode().boundsInRoot.center
        watchedLabel = LABEL
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(CONTAINER, useUnmergedTree = true).performTouchInput { click(rowCenter) }
        composeTestRule.onNodeWithTag(CONTAINER, useUnmergedTree = true).performTouchInput { longClick(rowCenter) }

        clicks.shouldBeEmpty()
    }

    @Test
    fun `should send the tap again given the label is gone`() {
        watchedLabel = LABEL
        showRow()

        watchedLabel = null
        composeTestRule.onNodeWithTag(ROW).performTouchInput { click() }

        clicks.shouldContainExactly("row")
    }

    @Test
    fun `should announce the label politely given a label`() {
        watchedLabel = LABEL
        showRow()

        overlay().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `should keep the label while it fades out given the label is gone`() {
        watchedLabel = LABEL
        showRow()
        composeTestRule.mainClock.autoAdvance = false

        dropLabelForThreeFrames()

        composeTestRule.onNodeWithText(LABEL).assertIsDisplayed()
    }

    @Test
    fun `should remove the label with no fade given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        watchedLabel = LABEL
        showRow()
        composeTestRule.mainClock.autoAdvance = false

        dropLabelForThreeFrames()

        composeTestRule.onNodeWithText(LABEL).assertDoesNotExist()
    }

    @Test
    fun `should keep the row height given a long label at twice the text scale`() {
        showRow(fontScale = 2f)
        val restingHeight = containerHeight()

        watchedLabel = LONG_LABEL

        containerHeight() shouldBe restingHeight
        overlay().getBoundsInRoot().let { it.bottom - it.top } shouldBe restingHeight
    }

    @Test
    fun `should end the label with an ellipsis given a long name`() {
        watchedLabel = LONG_LABEL
        showRow()

        val layouts = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(LONG_LABEL, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }

        layouts.single().lineCount shouldBe 1
        layouts.single().isLineEllipsized(0) shouldBe true
    }

    private fun overlay() = composeTestRule.onNodeWithTag(TAG)

    private fun containerHeight() =
        composeTestRule.onNodeWithTag(CONTAINER, useUnmergedTree = true).getBoundsInRoot().let { it.bottom - it.top }

    private fun dropLabelForThreeFrames() {
        watchedLabel = null
        repeat(3) {
            composeTestRule.waitForIdle()
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.waitForIdle()
    }

    private fun showRow(fontScale: Float = 1f) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                TvManiacTheme {
                    WatchedRowOverlay(
                        watchedLabel = watchedLabel,
                        shape = RoundedCornerShape(8.dp),
                        testTag = TAG,
                        modifier = Modifier.testTag(CONTAINER),
                    ) {
                        Text(
                            text = "Episode",
                            modifier = Modifier
                                .testTag(ROW)
                                .fillMaxWidth()
                                .height(100.dp)
                                .combinedClickable(onClick = { clicks.add("row") }, onLongClick = { clicks.add("hold") }),
                        )
                    }
                }
            }
        }
    }

    private companion object {
        private const val ROW = "row"
        private const val TAG = "watched"
        private const val CONTAINER = "container"
        private const val LABEL = "Watched S01E02 · Pilot"
        private const val LONG_LABEL = "Watched S06E01 · The One With The Very Long Episode Name That Cannot Fit On A Line"
    }
}
