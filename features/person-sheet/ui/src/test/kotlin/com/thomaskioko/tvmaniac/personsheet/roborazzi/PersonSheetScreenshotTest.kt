package com.thomaskioko.tvmaniac.personsheet.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetState
import com.thomaskioko.tvmaniac.personsheet.ui.PersonSheet
import com.thomaskioko.tvmaniac.personsheet.ui.previewContentState
import com.thomaskioko.tvmaniac.personsheet.ui.previewErrorState
import com.thomaskioko.tvmaniac.personsheet.ui.previewGermanState
import com.thomaskioko.tvmaniac.personsheet.ui.previewLoadingState
import com.thomaskioko.tvmaniac.personsheet.ui.previewMinimalState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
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
class PersonSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun personSheetLoading() {
        capture("PersonSheetLoading", previewLoadingState)
    }

    @Test
    fun personSheetContent() {
        captureWholeSheet("PersonSheetContent", previewContentState, densityScale = 0.6f, fontScale = 1f)
    }

    @Test
    fun personSheetNoBiographyNoOtherShows() {
        capture("PersonSheetNoBiographyNoOtherShows", previewMinimalState)
    }

    @Test
    fun personSheetError() {
        capture("PersonSheetError", previewErrorState)
    }

    @Test
    fun personSheetContentError() {
        capture("PersonSheetContentError", previewContentState.copy(message = UiMessage(message = "You're offline", id = 1L)))
    }

    @Test
    fun personSheetContentGermanLargeFont() {
        captureWholeSheet("PersonSheetContentGermanLargeFont", previewGermanState, densityScale = 0.4f, fontScale = 2f)
    }

    private fun captureWholeSheet(name: String, state: PersonSheetState, densityScale: Float, fontScale: Float) {
        composeTestRule.captureMultiDevice(name) {
            val density = LocalDensity.current.density * densityScale
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacBackground {
                    PersonSheet(state = state, onAction = {})
                }
            }
        }
    }

    private fun capture(name: String, state: PersonSheetState) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground {
                PersonSheet(state = state, onAction = {})
            }
        }
    }
}
