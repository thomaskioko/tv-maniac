package com.thomaskioko.tvmaniac.episodetracking.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.episodetracking.ui.MarkConfirmationContent
import com.thomaskioko.tvmaniac.episodetracking.ui.countFailedState
import com.thomaskioko.tvmaniac.episodetracking.ui.countState
import com.thomaskioko.tvmaniac.episodetracking.ui.errorState
import com.thomaskioko.tvmaniac.episodetracking.ui.loadingState
import com.thomaskioko.tvmaniac.episodetracking.ui.zeroCountState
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
class MarkConfirmationScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun markConfirmationWithCount() {
        composeTestRule.captureMultiDevice("MarkConfirmationWithCount") {
            TvManiacBackground {
                MarkConfirmationContent(state = countState, onAction = {})
            }
        }
    }

    @Test
    fun markConfirmationLoading() {
        composeTestRule.captureMultiDevice("MarkConfirmationLoading") {
            TvManiacBackground {
                MarkConfirmationContent(state = loadingState, onAction = {})
            }
        }
    }

    @Test
    fun markConfirmationZeroCount() {
        composeTestRule.captureMultiDevice("MarkConfirmationZeroCount") {
            TvManiacBackground {
                MarkConfirmationContent(state = zeroCountState, onAction = {})
            }
        }
    }

    @Test
    fun markConfirmationError() {
        composeTestRule.captureMultiDevice("MarkConfirmationError") {
            TvManiacBackground {
                MarkConfirmationContent(state = errorState, onAction = {})
            }
        }
    }

    @Test
    fun markConfirmationCountFailed() {
        composeTestRule.captureMultiDevice("MarkConfirmationCountFailed") {
            TvManiacBackground {
                MarkConfirmationContent(state = countFailedState, onAction = {})
            }
        }
    }
}
