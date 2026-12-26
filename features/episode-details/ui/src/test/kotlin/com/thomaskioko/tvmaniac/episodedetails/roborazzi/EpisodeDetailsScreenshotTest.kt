package com.thomaskioko.tvmaniac.episodedetails.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.ui.EpisodeDetailsContent
import com.thomaskioko.tvmaniac.episodedetails.ui.previewErrorState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewInlineErrorState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLastEpisodeState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLoadingState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewNoCreditsState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewWatchedState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

private const val WHOLE_SCREEN_SCALE = 0.65f
private const val LARGE_TEXT_SCREEN_SCALE = 0.45f

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodeDetailsScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun episodeDetailsLoading() {
        capture("EpisodeDetailsLoading", previewLoadingState, densityScale = 1f)
    }

    @Test
    fun episodeDetailsError() {
        capture("EpisodeDetailsError", previewErrorState, densityScale = 1f)
    }

    @Test
    fun episodeDetailsErrorOverSavedData() {
        capture("EpisodeDetailsErrorOverSavedData", previewInlineErrorState)
    }

    @Test
    fun episodeDetailsUnwatched() {
        capture("EpisodeDetailsUnwatched", previewState)
    }

    @Test
    fun episodeDetailsWatchedTwice() {
        capture("EpisodeDetailsWatchedTwice", previewWatchedState)
    }

    @Test
    fun episodeDetailsNoCreditsNoImage() {
        capture("EpisodeDetailsNoCreditsNoImage", previewNoCreditsState)
    }

    @Test
    fun episodeDetailsLastEpisode() {
        capture("EpisodeDetailsLastEpisode", previewLastEpisodeState)
    }

    @Test
    fun episodeDetailsNextEpisodeLoading() {
        capture("EpisodeDetailsNextEpisodeLoading", previewState.copy(selectedEpisodeId = 3, episode = null))
    }

    @Test
    fun episodeDetailsLargeText() {
        capture(
            name = "EpisodeDetailsLargeText",
            state = previewWatchedState.copy(adjacentSeason = previewLastEpisodeState.adjacentSeason),
            densityScale = LARGE_TEXT_SCREEN_SCALE,
            fontScale = 2f,
        )
    }

    private fun capture(
        name: String,
        state: EpisodeDetailsState,
        densityScale: Float = WHOLE_SCREEN_SCALE,
        fontScale: Float = 1f,
    ) {
        composeTestRule.captureMultiDevice(name) {
            val density = LocalDensity.current.density * densityScale
            CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = fontScale)) {
                TvManiacBackground {
                    EpisodeDetailsContent(state = state, onAction = {})
                }
            }
        }
    }
}
