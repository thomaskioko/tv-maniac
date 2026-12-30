package com.thomaskioko.tvmaniac.compose.roborazzi

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thomaskioko.tvmaniac.compose.components.BadgeEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.CompactEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ProgressEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class EpisodeCardScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun compactEpisodeCard() {
        capture("CompactEpisodeCard") { CompactCard() }
    }

    @Test
    fun compactEpisodeCardWatchedCover() {
        capture("CompactEpisodeCard_WatchedCover") { CompactCard(isWatched = true, watchedLabel = WATCHED_LABEL) }
    }

    @Test
    fun compactEpisodeCardUnknownAirDateFrench() {
        capture("CompactEpisodeCard_UnknownAirDateFrench") {
            French { CompactCard(hasAired = false) }
        }
    }

    @Test
    fun posterEpisodeCard() {
        capture("PosterEpisodeCard") {
            Box {
                PosterEpisodeCard(
                    showName = "The Walking Dead: Daryl Dixon",
                    episodeNumber = "S02E01",
                    imageUrl = null,
                    runtime = "45 min",
                    testTag = "",
                    onClick = {},
                    onLongClick = {},
                )
            }
        }
    }

    @Test
    fun progressEpisodeRow() {
        capture("ProgressEpisodeRow") { ProgressRow() }
    }

    @Test
    fun progressEpisodeRowWatchedCover() {
        capture("ProgressEpisodeRow_WatchedCover") { ProgressRow(watchedLabel = WATCHED_LABEL) }
    }

    @Test
    fun badgeEpisodeRow() {
        capture("BadgeEpisodeRow") { BadgeRow() }
    }

    @Test
    fun badgeEpisodeRowWatchedCover() {
        capture("BadgeEpisodeRow_WatchedCover") { BadgeRow(watchedLabel = WATCHED_LABEL) }
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground { content() }
        }
    }

    @Composable
    private fun CompactCard(isWatched: Boolean = false, hasAired: Boolean = true, watchedLabel: String? = null) {
        CompactEpisodeCard(
            episodeId = 2L,
            episodeNumber = "S01 | E02",
            episodeTitle = "Glorious Purpose",
            imageUrl = null,
            isWatched = isWatched,
            hasAired = hasAired,
            daysUntilAir = null,
            watchedLabel = watchedLabel,
            menuItems = persistentListOf(),
            testTag = "",
            markWatchedTestTag = "",
            onClick = {},
            onMarkWatched = {},
        )
    }

    @Composable
    private fun ProgressRow(watchedLabel: String? = null) {
        ProgressEpisodeRow(
            episodeId = 2L,
            showName = "The Walking Dead: Daryl Dixon",
            episodeNumber = "S02E01",
            remainingEpisodes = 7L,
            runtime = "45 min",
            episodeTitle = "L'âme Perdue",
            imageUrl = null,
            watchedCount = 3L,
            totalCount = 10L,
            watchedLabel = watchedLabel,
            menuItems = persistentListOf(),
            testTag = "",
            markWatchedTestTag = "",
            onClick = {},
            onShowTitleClick = {},
            onMarkWatched = {},
        )
    }

    @Composable
    private fun BadgeRow(watchedLabel: String? = null) {
        BadgeEpisodeRow(
            episodeId = 2L,
            showName = "The Walking Dead: Daryl Dixon",
            episodeNumber = "S02 | E01",
            remainingEpisodes = 7L,
            episodeTitle = "L'âme Perdue",
            imageUrl = null,
            premiereLabel = "PREMIERE",
            newLabel = null,
            watchedLabel = watchedLabel,
            menuItems = persistentListOf(),
            testTag = "",
            onClick = {},
            onShowTitleClick = {},
            onMarkWatched = {},
        )
    }

    private companion object {
        const val WATCHED_LABEL = "Watched S01E02 · Glorious Purpose"
    }
}

@Composable
private fun French(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.FRENCH) }
    CompositionLocalProvider(LocalContext provides context.createConfigurationContext(configuration), content = content)
}
