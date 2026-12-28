package com.thomaskioko.tvmaniac.ui.upnext.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.ui.upnext.UpNextListScreen
import kotlinx.collections.immutable.persistentListOf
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
class UpNextListScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun upNextListScreenLoadingState() {
        composeTestRule.captureMultiDevice("UpNextListScreenLoadingState") {
            TvManiacBackground {
                UpNextListScreen(
                    state = UpNextState(
                        isLoading = true,
                        episodes = persistentListOf(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextListScreenEmptyState() {
        composeTestRule.captureMultiDevice("UpNextListScreenEmptyState") {
            TvManiacBackground {
                UpNextListScreen(
                    state = UpNextState(
                        isLoading = false,
                        episodes = persistentListOf(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextListScreenContentLoaded() {
        composeTestRule.captureMultiDevice("UpNextListScreenContentLoaded") {
            TvManiacBackground {
                UpNextListScreen(
                    state = UpNextState(
                        isLoading = false,
                        episodes = sampleEpisodes(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextListScreenErrorState() {
        composeTestRule.captureMultiDevice("UpNextListScreenErrorState") {
            TvManiacBackground {
                UpNextListScreen(
                    state = UpNextState(
                        isLoading = false,
                        episodes = persistentListOf(),
                        message = UiMessage(message = "Couldn't refresh Up Next. No response from Trakt. Check your connection and try again."),
                    ),
                    onAction = {},
                )
            }
        }
    }
}
