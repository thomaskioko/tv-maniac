package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@LooperMode(LooperMode.Mode.PAUSED)
internal class MarkWatchedButtonTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val pulses = mutableListOf<HapticFeedbackType>()

    @Test
    fun `should vibrate once given the button is held`() {
        holdButton(isHapticEnabled = true)

        pulses.shouldContainExactly(HapticFeedbackType.LongPress)
    }

    @Test
    fun `should not vibrate given the button is held and haptics are off`() {
        holdButton(isHapticEnabled = false)

        pulses.shouldBeEmpty()
    }

    private fun holdButton(isHapticEnabled: Boolean) {
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                pulses.add(hapticFeedbackType)
            }
        }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                TvManiacTheme {
                    MarkWatchedButton(
                        isWatched = false,
                        isUpdating = false,
                        onToggle = {},
                        modifier = Modifier.testTag("button"),
                        onLongPress = {},
                        hapticEnabled = isHapticEnabled,
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("button").performTouchInput { longClick() }
    }
}
