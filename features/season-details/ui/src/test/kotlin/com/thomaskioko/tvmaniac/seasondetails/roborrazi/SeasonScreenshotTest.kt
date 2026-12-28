package com.thomaskioko.tvmaniac.seasondetails.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.seasondetails.ui.SeasonDetailsScreen
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsEpisodesError
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsLoaded
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsRated
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsUnaired
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsWithCast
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
class SeasonScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun seasonDetailsScreenContentLoadedState() {
        composeTestRule.captureMultiDevice("SeasonDetailsLoadedContent") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsLoaded,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenCastState() {
        composeTestRule.captureMultiDevice("SeasonDetailsCast") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsWithCast,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenRatedState() {
        composeTestRule.captureMultiDevice("SeasonDetailsRatedState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsRated,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenEpisodesErrorState() {
        composeTestRule.captureMultiDevice("SeasonDetailsEpisodesErrorState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsEpisodesError,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenFullScreenErrorState() {
        composeTestRule.captureMultiDevice("SeasonDetailsFullScreenErrorState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsEpisodesError.copy(seasonOverview = ""),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenUnairedState() {
        composeTestRule.captureMultiDevice("SeasonDetailsUnairedState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsUnaired,
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenUnairedWithOverviewState() {
        composeTestRule.captureMultiDevice("SeasonDetailsUnairedWithOverviewState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsUnaired.copy(seasonOverview = "Loki returns to the Time Variance Authority."),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenNoOverviewState() {
        composeTestRule.captureMultiDevice("SeasonDetailsNoOverviewState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsLoaded.copy(seasonOverview = ""),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun seasonDetailsScreenErrorState() {
        composeTestRule.captureMultiDevice("SeasonDetailsErrorState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = seasonDetailsLoaded.copy(message = UiMessage("Couldn't load the season. TMDB no longer has this item.")),
                    onAction = {},
                )
            }
        }
    }
}
