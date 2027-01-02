package com.thomaskioko.tvmaniac.ui.upcoming.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingGroup
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingShowUiModel
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.ui.upcoming.UpcomingScreen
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
class UpcomingScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun upcomingScreenLoaded() = capture("UpcomingScreenLoaded", loadedState)

    @Test
    fun upcomingScreenEmpty() = capture("UpcomingScreenEmpty", UpcomingState(isLoading = false))

    @Test
    fun upcomingScreenLoading() = capture("UpcomingScreenLoading", UpcomingState())

    @Test
    fun upcomingScreenGermanLargeTextSmallPhone() = capture(
        name = "UpcomingScreenGermanLargeTextSmallPhone",
        state = germanState,
        densityScale = SMALL_PHONE_DENSITY_SCALE,
        fontScale = 1.5f,
    )

    private fun capture(name: String, state: UpcomingState, densityScale: Float = 1f, fontScale: Float = 1f) {
        composeTestRule.captureMultiDevice(name) {
            CompositionLocalProvider(LocalDensity provides Density(density = LocalDensity.current.density * densityScale, fontScale = fontScale)) {
                TvManiacBackground {
                    UpcomingScreen(state = state, onAction = {})
                }
            }
        }
    }

    private val loadedState = UpcomingState(
        isLoading = false,
        groups = persistentListOf(
            UpcomingGroup(
                title = "This Week",
                shows = persistentListOf(
                    show(showId = 1, showName = "Severance", episodeText = "S03E01 · Sat, Jan 2 · 21:00", daysNumber = null, daysText = "Today"),
                    show(showId = 2, showName = "The Last of Us", episodeText = "S03E02 · Sun, Jan 3", daysNumber = null, daysText = "Tomorrow"),
                ),
            ),
            UpcomingGroup(
                title = "January",
                shows = persistentListOf(
                    show(showId = 3, showName = "3 Body Problem", episodeText = "S02E01 - E06 · Thu, Jan 14 · 09:00", daysNumber = "12", daysText = "days"),
                    show(showId = 4, showName = "The Lord of the Rings: The Rings of Power", episodeText = "S03E01 · Fri, Jan 22", daysNumber = "20", daysText = "days"),
                ),
            ),
            UpcomingGroup(
                title = "January 2028",
                shows = persistentListOf(
                    show(showId = 5, showName = "Andor", episodeText = "S03E01 · Mon, Jan 3", daysNumber = "366", daysText = "days"),
                ),
            ),
        ),
    )

    private val germanState = UpcomingState(
        isLoading = false,
        groups = persistentListOf(
            UpcomingGroup(
                title = "Diese Woche",
                shows = persistentListOf(
                    show(showId = 1, showName = "Severance", episodeText = "S03E01 · So., 3. Jan. · 21:00", daysNumber = null, daysText = "Morgen"),
                ),
            ),
            UpcomingGroup(
                title = "Januar",
                shows = persistentListOf(
                    show(showId = 2, showName = "3 Body Problem", episodeText = "S02E01 - E06 · Do., 14. Jan. · 09:00", daysNumber = "12", daysText = "Tage"),
                ),
            ),
        ),
    )

    private fun show(showId: Long, showName: String, episodeText: String, daysNumber: String?, daysText: String) = UpcomingShowUiModel(
        showId = showId,
        showName = showName,
        posterUrl = null,
        episodeText = episodeText,
        daysNumber = daysNumber,
        daysText = daysText,
        contentDescription = showName,
    )

    private companion object {
        private const val SMALL_PHONE_DENSITY_SCALE = 1.28f
    }
}
