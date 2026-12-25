package com.thomaskioko.tvmaniac.castlist.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.castlist.presenter.CastListState
import com.thomaskioko.tvmaniac.castlist.ui.CastListSheet
import com.thomaskioko.tvmaniac.castlist.ui.previewCastState
import com.thomaskioko.tvmaniac.castlist.ui.previewCrewOnlyState
import com.thomaskioko.tvmaniac.castlist.ui.previewCrewQueryState
import com.thomaskioko.tvmaniac.castlist.ui.previewCrewState
import com.thomaskioko.tvmaniac.castlist.ui.previewNoResultsState
import com.thomaskioko.tvmaniac.castlist.ui.previewQueryState
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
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
class CastListScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun castListCast() {
        capture("CastListCast", previewCastState)
    }

    @Test
    fun castListCrew() {
        capture("CastListCrew", previewCrewState)
    }

    @Test
    fun castListQueryResults() {
        capture("CastListQueryResults", previewQueryState)
    }

    @Test
    fun castListNoResults() {
        capture("CastListNoResults", previewNoResultsState)
    }

    @Test
    fun castListCrewOnly() {
        capture("CastListCrewOnly", previewCrewOnlyState)
    }

    @Test
    fun castListCrewQueryResults() {
        capture("CastListCrewQueryResults", previewCrewQueryState)
    }

    private fun capture(name: String, state: CastListState) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground {
                CastListSheet(state = state, onAction = {})
            }
        }
    }
}
