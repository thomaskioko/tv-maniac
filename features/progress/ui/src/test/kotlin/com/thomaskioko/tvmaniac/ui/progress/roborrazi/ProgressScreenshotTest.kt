package com.thomaskioko.tvmaniac.ui.progress.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.ui.progress.ProgressScreen
import kotlinx.collections.immutable.ImmutableList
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
class ProgressScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun progressScreenUpNextTab() {
        composeTestRule.captureMultiDevice("ProgressScreenUpNextTab") {
            TvManiacBackground {
                ProgressScreenWithPages(selectedPage = 0, isLoading = false)
            }
        }
    }

    @Test
    fun progressScreenUpcomingTab() {
        composeTestRule.captureMultiDevice("ProgressScreenUpcomingTab") {
            TvManiacBackground {
                ProgressScreenWithPages(selectedPage = 1, isLoading = false)
            }
        }
    }

    @Test
    fun progressScreenCalendarTab() {
        composeTestRule.captureMultiDevice("ProgressScreenCalendarTab") {
            TvManiacBackground {
                ProgressScreenWithPages(selectedPage = 2, isLoading = false)
            }
        }
    }

    @Test
    fun progressScreenGermanSmallPhone() {
        composeTestRule.captureMultiDevice("ProgressScreenGermanSmallPhone") {
            val density = Density(density = LocalDensity.current.density * 1.28f, fontScale = 1.5f)
            CompositionLocalProvider(LocalDensity provides density) {
                TvManiacBackground {
                    ProgressScreenWithPages(
                        selectedPage = 1,
                        isLoading = false,
                        tabs = persistentListOf("Als Nächstes", "Demnächst", "Kalender"),
                    )
                }
            }
        }
    }

    @Test
    fun progressScreenLoading() {
        composeTestRule.captureMultiDevice("ProgressScreenLoading") {
            TvManiacBackground {
                ProgressScreenWithPages(selectedPage = 0, isLoading = true)
            }
        }
    }
}

@Composable
private fun ProgressScreenWithPages(
    selectedPage: Int,
    isLoading: Boolean,
    tabs: ImmutableList<String> = persistentListOf("Up Next", "Upcoming", "Calendar"),
) {
    ProgressScreen(
        selectedPage = selectedPage,
        isLoading = isLoading,
        tabs = tabs,
        modifier = Modifier,
        upNextContent = { PagePlaceholder("Up Next page") },
        upcomingContent = { PagePlaceholder("Upcoming page") },
        calendarContent = { PagePlaceholder("Calendar page") },
    )
}

@Composable
private fun PagePlaceholder(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text)
    }
}
