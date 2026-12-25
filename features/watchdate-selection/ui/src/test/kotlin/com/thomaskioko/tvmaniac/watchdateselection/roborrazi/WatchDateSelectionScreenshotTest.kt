package com.thomaskioko.tvmaniac.watchdateselection.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.watchdateselection.ui.WatchDateSelectionContent
import com.thomaskioko.tvmaniac.watchdateselection.ui.editState
import com.thomaskioko.tvmaniac.watchdateselection.ui.editUnknownDateState
import com.thomaskioko.tvmaniac.watchdateselection.ui.episodeState
import com.thomaskioko.tvmaniac.watchdateselection.ui.errorState
import com.thomaskioko.tvmaniac.watchdateselection.ui.noAirDateState
import com.thomaskioko.tvmaniac.watchdateselection.ui.pickedDateState
import com.thomaskioko.tvmaniac.watchdateselection.ui.seasonState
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
class WatchDateSelectionScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun watchDateSelectionDefault() {
        composeTestRule.captureMultiDevice("WatchDateSelectionDefault") {
            TvManiacBackground {
                WatchDateSelectionContent(state = episodeState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionReleaseDateDisabled() {
        composeTestRule.captureMultiDevice("WatchDateSelectionReleaseDateDisabled") {
            TvManiacBackground {
                WatchDateSelectionContent(state = noAirDateState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionPickedDate() {
        composeTestRule.captureMultiDevice("WatchDateSelectionPickedDate") {
            TvManiacBackground {
                WatchDateSelectionContent(state = pickedDateState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionEditWithDate() {
        composeTestRule.captureMultiDevice("WatchDateSelectionEditWithDate") {
            TvManiacBackground {
                WatchDateSelectionContent(state = editState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionEditWithUnknownDate() {
        composeTestRule.captureMultiDevice("WatchDateSelectionEditWithUnknownDate") {
            TvManiacBackground {
                WatchDateSelectionContent(state = editUnknownDateState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionSeason() {
        composeTestRule.captureMultiDevice("WatchDateSelectionSeason") {
            TvManiacBackground {
                WatchDateSelectionContent(state = seasonState, onAction = {})
            }
        }
    }

    @Test
    fun watchDateSelectionError() {
        composeTestRule.captureMultiDevice("WatchDateSelectionError") {
            TvManiacBackground {
                WatchDateSelectionContent(state = errorState, onAction = {})
            }
        }
    }
}
