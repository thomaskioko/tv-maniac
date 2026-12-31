package com.thomaskioko.tvmaniac.changelog.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogState
import com.thomaskioko.tvmaniac.changelog.ui.ChangeLogScreen
import com.thomaskioko.tvmaniac.changelog.ui.previewGermanState
import com.thomaskioko.tvmaniac.changelog.ui.previewOneVersionState
import com.thomaskioko.tvmaniac.changelog.ui.previewThreeVersionsState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.screenshottests.captureTablet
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
class ChangeLogScreenScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun changeLogScreenOneVersion() {
        capture("ChangeLogScreenOneVersion", previewOneVersionState)
    }

    @Test
    fun changeLogScreenThreeVersions() {
        capture("ChangeLogScreenThreeVersions", previewThreeVersionsState)
    }

    @Test
    fun changeLogScreenGerman() {
        capture("ChangeLogScreenGerman", previewGermanState)
    }

    @Test
    fun changeLogScreenGermanLargestTextSmallPhone() {
        composeTestRule.captureMultiDevice("ChangeLogScreenGermanLargestTextSmallPhone") {
            val density = LocalDensity.current.density * SMALL_PHONE_DENSITY_SCALE
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = LARGEST_FONT_SCALE)) {
                ChangeLogScreen(state = previewGermanState, onAction = {})
            }
        }
    }

    @Test
    fun changeLogScreenTablet() {
        composeTestRule.captureTablet("ChangeLogScreenTablet") {
            ChangeLogScreen(state = previewThreeVersionsState, onAction = {})
        }
    }

    private fun capture(name: String, state: ChangeLogState) {
        composeTestRule.captureMultiDevice(name) {
            ChangeLogScreen(state = state, onAction = {})
        }
    }
}
