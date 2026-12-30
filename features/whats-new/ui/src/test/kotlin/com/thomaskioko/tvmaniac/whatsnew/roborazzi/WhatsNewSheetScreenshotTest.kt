package com.thomaskioko.tvmaniac.whatsnew.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import com.thomaskioko.tvmaniac.whatsnew.ui.WhatsNewSheet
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class WhatsNewSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun whatsNewSheetOneHighlight() {
        capture("WhatsNewSheetOneHighlight", previewOneHighlightState)
    }

    @Test
    fun whatsNewSheetOneHighlightWithHint() {
        capture("WhatsNewSheetOneHighlightWithHint", previewOneHighlightHintState)
    }

    @Test
    fun whatsNewSheetFourHighlights() {
        capture("WhatsNewSheetFourHighlights", previewFourHighlightsState)
    }

    @Test
    fun whatsNewSheetFourHighlightsWithHint() {
        capture("WhatsNewSheetFourHighlightsWithHint", previewFourHighlightsHintState)
    }

    @Test
    fun whatsNewSheetGerman() {
        capture("WhatsNewSheetGerman", previewGermanState)
    }

    @Test
    fun whatsNewSheetGermanLargestTextSmallPhone() {
        composeTestRule.captureMultiDevice("WhatsNewSheetGermanLargestTextSmallPhone") {
            val density = LocalDensity.current.density * SMALL_PHONE_DENSITY_SCALE
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = LARGEST_FONT_SCALE)) {
                TvManiacBackground {
                    WhatsNewSheet(state = previewGermanState, onAction = {})
                }
            }
        }
    }

    private fun capture(name: String, state: WhatsNewState) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground {
                WhatsNewSheet(state = state, onAction = {})
            }
        }
    }
}
