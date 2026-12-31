package com.thomaskioko.tvmaniac.discover.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.ui.discoverUpNextContentSuccess
import com.thomaskioko.tvmaniac.discover.ui.section.DiscoverUpNextSection
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import kotlinx.collections.immutable.toImmutableList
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
class DiscoverUpNextSectionScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun discoverUpNextSectionDetailed() {
        capture("DiscoverUpNextSectionDetailed", DiscoverCardStyle.Detailed)
    }

    @Test
    fun discoverUpNextSectionCompact() {
        capture("DiscoverUpNextSectionCompact", DiscoverCardStyle.Compact)
    }

    @Test
    fun discoverUpNextSectionPoster() {
        capture("DiscoverUpNextSectionPoster", DiscoverCardStyle.Poster)
    }

    @Test
    fun discoverUpNextSectionDetailedWatched() {
        capture("DiscoverUpNextSectionDetailedWatched", DiscoverCardStyle.Detailed, watchedLabel = WATCHED_LABEL)
    }

    @Test
    fun discoverUpNextSectionCompactWatched() {
        capture("DiscoverUpNextSectionCompactWatched", DiscoverCardStyle.Compact, watchedLabel = WATCHED_LABEL)
    }

    @Test
    fun discoverUpNextSectionPosterWatched() {
        capture("DiscoverUpNextSectionPosterWatched", DiscoverCardStyle.Poster, watchedLabel = WATCHED_LABEL)
    }

    private fun capture(name: String, cardStyle: DiscoverCardStyle, watchedLabel: String? = null) {
        val episodes = discoverUpNextContentSuccess.nextEpisodes
            .mapIndexed { index, episode -> if (index == 0) episode.copy(watchedLabel = watchedLabel) else episode }
            .toImmutableList()
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground {
                DiscoverUpNextSection(
                    state = discoverUpNextContentSuccess.copy(nextEpisodes = episodes, cardStyle = cardStyle),
                    title = "Up Next",
                    onAction = {},
                )
            }
        }
    }

    private companion object {
        const val WATCHED_LABEL = "Watched S02E01 · L'âme Perdue"
    }
}
