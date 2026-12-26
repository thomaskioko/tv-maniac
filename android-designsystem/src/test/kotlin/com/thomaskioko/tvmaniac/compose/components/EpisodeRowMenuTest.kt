package com.thomaskioko.tvmaniac.compose.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.compose.ui.unit.width
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.ImmutableList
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
internal class EpisodeRowMenuTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()
    private val pulses = mutableListOf<HapticFeedbackType>()
    private var errorColors: ColorScheme? = null
    private var episodeId by mutableLongStateOf(1L)
    private var rowItems by mutableStateOf(menuItems())

    @Test
    fun `should open the menu with its items given the row is held`() {
        showRow()

        holdRow()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
        composeTestRule.onNodeWithText("Mark watched").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stop tracking").assertIsDisplayed()
        clicks.shouldBeEmpty()
    }

    @Test
    fun `should open the menu given a row without a tap action is held`() {
        showRow(isTappable = false)

        holdRow()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
    }

    @Test
    fun `should give no long press given the menu has no item`() {
        showRow(items = persistentListOf())

        row().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
        holdRow()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
    }

    @Test
    fun `should give no long press given a row without a tap action has no item`() {
        showRow(items = persistentListOf(), isTappable = false)

        row().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
    }

    @Test
    fun `should name the long press given the menu has items`() {
        showRow()

        longPressLabel() shouldBe "More"
    }

    @Test
    fun `should name the long press given a row without a tap action`() {
        showRow(isTappable = false)

        longPressLabel() shouldBe "More"
        row().performSemanticsAction(SemanticsActions.OnLongClick)
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
    }

    @Test
    fun `should report the item and close the menu given an item is tapped`() {
        showRow()
        holdRow()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem("MarkWatched")).performClick()

        clicks.shouldContainExactly("MarkWatched")
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
    }

    @Test
    fun `should report the tap given the row is tapped`() {
        showRow()

        row().performClick()

        clicks.shouldContainExactly("row")
    }

    @Test
    fun `should pulse once given the row is held`() {
        showRow()

        holdRow()

        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should pulse once given a row without a tap action is held`() {
        showRow(isTappable = false)

        holdRow()

        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should not pulse given haptic feedback is turned off`() {
        showRow(isHapticEnabled = false)

        holdRow()

        pulses.shouldBeEmpty()
    }

    @Test
    fun `should open the menu given the poster of the row is held`() {
        showPosterRow()

        composeTestRule.onNodeWithText("Poster").performTouchInput { longClick() }

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should not pulse given the poster is held and haptic feedback is turned off`() {
        showPosterRow(isHapticEnabled = false)

        composeTestRule.onNodeWithText("Poster").performTouchInput { longClick() }

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
        pulses.shouldBeEmpty()
    }

    @Test
    fun `should separate the groups given an item starts one`() {
        showRow()
        holdRow()

        val first = itemBounds("MarkWatched")
        val second = itemBounds("MarkSeason")
        val third = itemBounds("StopTracking")

        (third.top - second.bottom).value shouldBeGreaterThan (second.top - first.bottom).value
    }

    @Test
    fun `should show the destructive item in the error color`() {
        showRow()
        holdRow()

        textColor("Stop tracking") shouldBe errorColors!!.error
        (textColor("Mark watched") == errorColors!!.error) shouldBe false
    }

    @Test
    fun `should give the menu test tags to device tests as resource ids`() {
        showRow()
        holdRow()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU)
            .assert(SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true))
    }

    @Test
    fun `should grow the row given the menu is open`() {
        showRow()
        val restingWidth = rowWidth()

        holdRow()

        rowWidth() shouldBe (restingWidth * 1.02f plusOrMinus 0.5f)
    }

    @Test
    fun `should grow the row at once given reduced motion is on`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        showRow()
        val restingWidth = rowWidth()

        openMenuForThreeFrames()

        rowWidth() shouldBe (restingWidth * 1.02f plusOrMinus 0.5f)
    }

    @Test
    fun `should grow the row over time given reduced motion is off`() {
        showRow()
        val restingWidth = rowWidth()

        openMenuForThreeFrames()

        rowWidth() shouldBeLessThan restingWidth * 1.015f
    }

    @Test
    fun `should close the menu given the row changes to another episode`() {
        showRow()
        holdRow()

        episodeId = 2L

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        holdRow()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertIsDisplayed()
    }

    @Test
    fun `should remove the menu after one frame given the row changes to another episode`() {
        showRow()
        holdRow()
        composeTestRule.mainClock.autoAdvance = false

        episodeId = 2L
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem("MarkWatched")).assertDoesNotExist()
    }

    @Test
    fun `should keep the menu open given the items change and the episode does not`() {
        showPosterRow()
        composeTestRule.onNodeWithText("Poster").performTouchInput { longClick() }

        rowItems = persistentListOf(item("MarkUnwatched", "Mark unwatched"))

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem("MarkUnwatched")).assertIsDisplayed()
    }

    @Test
    fun `should keep the menu in its place while it closes given the row has no more items`() {
        showPosterRow()
        composeTestRule.onNodeWithText("Poster").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        val openBounds = composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).getBoundsInRoot()

        composeTestRule.mainClock.autoAdvance = false
        rowItems = persistentListOf()
        repeat(2) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }

        val closingBounds = composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).getBoundsInRoot()
        closingBounds.size shouldBe openBounds.size
    }

    @Test
    fun `should keep the menu closed given the items go and come back`() {
        showPosterRow()
        composeTestRule.onNodeWithText("Poster").performTouchInput { longClick() }

        rowItems = persistentListOf()
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
        rowItems = menuItems()

        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.MENU).assertDoesNotExist()
    }

    private fun row() = composeTestRule.onNodeWithTag(ROW)

    private fun openMenuForThreeFrames() {
        composeTestRule.mainClock.autoAdvance = false
        row().performSemanticsAction(SemanticsActions.OnLongClick)
        repeat(3) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
    }

    private fun holdRow() {
        row().performTouchInput { longClick() }
        composeTestRule.waitForIdle()
    }

    private fun rowWidth(): Float = row().getBoundsInRoot().width.value

    private fun itemBounds(key: String) =
        composeTestRule.onNodeWithTag(EpisodeActionsTestTags.menuItem(key)).getBoundsInRoot()

    private fun longPressLabel(): String? = row().fetchSemanticsNode().config[SemanticsActions.OnLongClick].label

    private fun textColor(text: String) = mutableListOf<TextLayoutResult>().also { layouts ->
        composeTestRule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
    }.single().layoutInput.style.color

    private fun showRow(
        items: ImmutableList<EpisodeRowMenuItem> = menuItems(),
        isTappable: Boolean = true,
        isHapticEnabled: Boolean = true,
    ) {
        setRowContent(isHapticEnabled) {
            EpisodeRowMenu(
                episodeId = episodeId,
                items = items,
                onClick = if (isTappable) ({ clicks.add("row") }) else null,
            ) { gestures, _ ->
                Text(
                    text = "Episode",
                    modifier = Modifier
                        .testTag(ROW)
                        .fillMaxWidth(0.9f)
                        .height(100.dp)
                        .then(gestures),
                )
            }
        }
    }

    private fun showPosterRow(isHapticEnabled: Boolean = true) {
        setRowContent(isHapticEnabled) {
            EpisodeRowMenu(episodeId = episodeId, items = rowItems) { _, openMenu ->
                PosterCard(imageUrl = null, title = "Poster", onLongClick = openMenu)
            }
        }
    }

    private fun setRowContent(isHapticEnabled: Boolean, content: @Composable () -> Unit) {
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                pulses.add(hapticFeedbackType)
            }
        }
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalHapticFeedback provides haptics,
                LocalHapticFeedbackEnabled provides isHapticEnabled,
            ) {
                TvManiacTheme {
                    errorColors = MaterialTheme.colorScheme
                    content()
                }
            }
        }
    }

    private fun menuItems(): ImmutableList<EpisodeRowMenuItem> = persistentListOf(
        item("MarkWatched", "Mark watched"),
        item("MarkSeason", "Mark season watched"),
        item("StopTracking", "Stop tracking", isDestructive = true, startsGroup = true),
    )

    private fun item(key: String, label: String, isDestructive: Boolean = false, startsGroup: Boolean = false) =
        EpisodeRowMenuItem(
            key = key,
            label = label,
            isDestructive = isDestructive,
            startsGroup = startsGroup,
            onClick = { clicks.add(key) },
        )

    private companion object {
        private const val ROW = "row"
    }
}
