package com.thomaskioko.tvmaniac.settings.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsEpisodeCardStyle
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class EpisodeCardStylePageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(episodeCardStyleState)
    private val pulses = mutableListOf<HapticFeedbackType>()
    private val labels = episodeCardStyleState.labels.episodeCardStyle

    @Test
    fun `should read the preview as one image given the page is open`() {
        show()

        composeTestRule.onNodeWithContentDescription(labels.previewDescription)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
        composeTestRule.onNodeWithText(labels.sampleEpisodeTitle).assertDoesNotExist()
    }

    @Test
    fun `should take no tap given the preview is tapped everywhere`() {
        show()

        composeTestRule.onNodeWithContentDescription(labels.previewDescription).performTouchInput {
            val step = 16.dp.toPx()
            var y = step / 2
            while (y < height) {
                var x = step / 2
                while (x < width) {
                    down(Offset(x, y))
                    up()
                    x += step
                }
                y += step
            }
        }

        pulses.shouldBeEmpty()
    }

    @Test
    fun `should reach each style and skip the preview given the tab key is pressed`() {
        assertKeyReachesStyles(Key.Tab)
    }

    @Test
    fun `should reach each style and skip the preview given the down key is pressed`() {
        assertKeyReachesStyles(Key.DirectionDown, styles = 1)
    }

    @Test
    fun `should show the new card at once given animations are off`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show()

        choose(SettingsEpisodeCardStyle.COMPACT)

        composeTestRule.onAllNodesWithText(labels.sampleEpisodeTitle, useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onNodeWithText(labels.sampleOverview, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `should keep the old card for a moment given the style changes`() {
        show()

        choose(SettingsEpisodeCardStyle.COMPACT)

        composeTestRule.onAllNodesWithText(labels.sampleEpisodeTitle, useUnmergedTree = true).assertCountEquals(2)
    }

    private fun assertKeyReachesStyles(key: Key, styles: Int = SettingsEpisodeCardStyle.entries.size) {
        var useKeyboard: () -> Unit = {}
        composeTestRule.setContent {
            val inputModeManager = LocalInputModeManager.current
            useKeyboard = { inputModeManager.requestInputMode(InputMode.Keyboard) }
            Page()
        }
        composeTestRule.runOnIdle { useKeyboard() }
        val insidePreview = isFocused() and hasAnyAncestor(hasContentDescription(labels.previewDescription))
        val reached = mutableSetOf<SettingsEpisodeCardStyle>()

        repeat(KEY_PRESSES) {
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            composeTestRule.onNode(insidePreview, useUnmergedTree = true).assertDoesNotExist()
            reached += SettingsEpisodeCardStyle.entries.filter { style ->
                composeTestRule.onAllNodes(isFocused() and hasTestTag(SettingsTestTags.episodeCardStyleChip(style.name)))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        }

        reached.shouldHaveAtLeastSize(styles)
    }

    private fun choose(style: SettingsEpisodeCardStyle) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            state = state.copy(episodeCardStyle = style)
            Snapshot.sendApplyNotifications()
        }
        composeTestRule.mainClock.advanceTimeBy(FRAMES_MILLIS)
    }

    private fun show() {
        composeTestRule.setContent { Page() }
    }

    @Composable
    private fun Page() {
        CompositionLocalProvider(LocalHapticFeedback provides RecordingHapticFeedback(pulses)) {
            TvManiacTheme {
                SettingsScreen(state = state, onAction = {})
            }
        }
    }
}

private class RecordingHapticFeedback(private val pulses: MutableList<HapticFeedbackType>) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        pulses += hapticFeedbackType
    }
}

private const val FRAMES_MILLIS = 160L
private const val KEY_PRESSES = 12
