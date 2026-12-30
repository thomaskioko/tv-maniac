package com.thomaskioko.tvmaniac.whatsnew.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import com.thomaskioko.tvmaniac.whatsnew.ui.WhatsNewScreen
import com.thomaskioko.tvmaniac.whatsnew.ui.previewFourHighlightsHintState
import com.thomaskioko.tvmaniac.whatsnew.ui.previewFourHighlightsState
import com.thomaskioko.tvmaniac.whatsnew.ui.previewGermanState
import com.thomaskioko.tvmaniac.whatsnew.ui.previewOneHighlightHintState
import com.thomaskioko.tvmaniac.whatsnew.ui.previewOneHighlightState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

private const val SMALL_PHONE_DENSITY_SCALE = 1.28f
private const val LARGEST_FONT_SCALE = 2f
private const val WIDE_SCREEN_DENSITY_SCALE = 0.5f

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WhatsNewScreenScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun whatsNewScreenOneHighlight() {
        capture("WhatsNewScreenOneHighlight", previewOneHighlightState)
    }

    @Test
    fun whatsNewScreenOneHighlightWithHint() {
        capture("WhatsNewScreenOneHighlightWithHint", previewOneHighlightHintState)
    }

    @Test
    fun whatsNewScreenFourHighlights() {
        capture("WhatsNewScreenFourHighlights", previewFourHighlightsState)
    }

    @Test
    fun whatsNewScreenFourHighlightsWithHint() {
        capture("WhatsNewScreenFourHighlightsWithHint", previewFourHighlightsHintState)
    }

    @Test
    fun whatsNewScreenGerman() {
        capture("WhatsNewScreenGerman", previewGermanState)
    }

    @Test
    fun whatsNewScreenGermanLargestTextSmallPhone() {
        composeTestRule.captureMultiDevice("WhatsNewScreenGermanLargestTextSmallPhone") {
            val density = LocalDensity.current.density * SMALL_PHONE_DENSITY_SCALE
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = LARGEST_FONT_SCALE)) {
                WhatsNewScreen(state = previewGermanState, onAction = {})
            }
        }
    }

    @Test
    fun whatsNewScreenWide() {
        composeTestRule.captureMultiDevice("WhatsNewScreenWide") {
            val density = LocalDensity.current.density * WIDE_SCREEN_DENSITY_SCALE
            CompositionLocalProvider(LocalDensity provides Density(density = density)) {
                WhatsNewScreen(state = previewFourHighlightsHintState, onAction = {})
            }
        }
    }

    private fun capture(name: String, state: WhatsNewState) {
        composeTestRule.captureMultiDevice(name) {
            WhatsNewScreen(state = state, onAction = {})
        }
    }
}
