package com.thomaskioko.tvmaniac.ui.upnext.roborrazi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.presentation.upnext.UpNextState
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.ui.upnext.UpNextScreen
import kotlinx.collections.immutable.persistentListOf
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
class UpNextScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun upNextScreenLoadingState() {
        composeTestRule.captureMultiDevice("UpNextScreenLoadingState") {
            TvManiacBackground {
                UpNextScreen(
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
    fun upNextScreenEmptyState() {
        composeTestRule.captureMultiDevice("UpNextScreenEmptyState") {
            TvManiacBackground {
                UpNextScreen(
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
    fun upNextScreenContentLoaded() {
        composeTestRule.captureMultiDevice("UpNextScreenContentLoaded") {
            TvManiacBackground {
                UpNextScreen(
                    state = UpNextState(
                        isLoading = false,
                        sortOption = UpNextSortOrder.LAST_WATCHED,
                        episodes = sampleEpisodes(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextScreenContentLoadedSortByAirDate() {
        composeTestRule.captureMultiDevice("UpNextScreenContentLoadedSortByAirDate") {
            TvManiacBackground {
                UpNextScreen(
                    state = UpNextState(
                        isLoading = false,
                        sortOption = UpNextSortOrder.AIR_DATE,
                        episodes = sampleEpisodes(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextScreenContentWithLoading() {
        composeTestRule.captureMultiDevice("UpNextScreenContentWithLoading") {
            TvManiacBackground {
                UpNextScreen(
                    state = UpNextState(
                        isLoading = true,
                        sortOption = UpNextSortOrder.LAST_WATCHED,
                        episodes = sampleEpisodes(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextScreenStartWatchingGroup() {
        composeTestRule.captureMultiDevice("UpNextScreenStartWatchingGroup") {
            TvManiacBackground {
                UpNextScreen(
                    state = UpNextState(
                        isLoading = false,
                        episodes = sampleEpisodes().take(2).toImmutableList(),
                        startWatching = unstartedEpisodes(),
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextScreenOnlyStartWatching() {
        composeTestRule.captureMultiDevice("UpNextScreenOnlyStartWatching") {
            TvManiacBackground {
                UpNextScreen(
                    state = UpNextState(isLoading = false, startWatching = unstartedEpisodes()),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun upNextScreenWatchedRow() {
        composeTestRule.captureMultiDevice("UpNextScreenWatchedRow") {
            TvManiacBackground {
                UpNextScreen(state = watchedRowState(), onAction = {})
            }
        }
    }

    @Test
    fun upNextScreenWatchedRowLargeText() {
        composeTestRule.captureMultiDevice("UpNextScreenWatchedRowLargeText") {
            LargeText {
                TvManiacBackground {
                    UpNextScreen(state = watchedRowState(), onAction = {})
                }
            }
        }
    }

    private fun unstartedEpisodes() = sampleEpisodes().drop(2)
        .map { it.copy(seasonNumber = 1, episodeNumber = 1, formattedEpisodeNumber = "S01E01", watchedCount = 0) }
        .toImmutableList()

    private fun watchedRowState() = UpNextState(
        isLoading = false,
        sortOption = UpNextSortOrder.LAST_WATCHED,
        episodes = sampleEpisodes().mapIndexed { index, episode ->
            if (index == 1) episode.copy(watchedLabel = "Watched S03E09 · The Rains of Castamere") else episode
        }.toImmutableList(),
    )
}

@Composable
private fun LargeText(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content = content)
}

internal fun sampleEpisodes() = listOf(
    UpNextEpisodeUiModel(
        showId = 1,
        showName = "Breaking Bad",
        imageUrl = null,
        showStatus = "Ended",
        showYear = "2008",
        episodeId = 101,
        episodeName = "Ozymandias",
        seasonId = 10,
        seasonNumber = 5,
        episodeNumber = 14,
        runtime = 47,
        overview = "Everyone copes with radically changed circumstances.",
        firstAired = null,
        seasonCount = 5,
        episodeCount = 62,
        watchedCount = 55,
        totalCount = 62,
        formattedEpisodeNumber = "S05E14",
        remainingEpisodes = 7,
        formattedRuntime = "47m",
        contentDescription = "Breaking Bad, S05E14, Ozymandias, 55 of 62 episodes watched, 5 hours 29 minutes left",
        timeLeft = "5h 29m left",
    ),
    UpNextEpisodeUiModel(
        showId = 2,
        showName = "Game of Thrones",
        imageUrl = null,
        showStatus = "Ended",
        showYear = "2011",
        episodeId = 201,
        episodeName = "The Rains of Castamere",
        seasonId = 20,
        seasonNumber = 3,
        episodeNumber = 9,
        runtime = 52,
        overview = "Robb and Catelyn receive an important dinner invitation.",
        firstAired = null,
        seasonCount = 8,
        episodeCount = 73,
        watchedCount = 20,
        totalCount = 73,
        formattedEpisodeNumber = "S03E09",
        remainingEpisodes = 53,
        formattedRuntime = "52m",
        contentDescription = "Game of Thrones, S03E09, The Rains of Castamere, 20 of 73 episodes watched, 45 hours 56 minutes left",
        timeLeft = "45h 56m left",
    ),
    UpNextEpisodeUiModel(
        showId = 3,
        showName = "Stranger Things",
        imageUrl = null,
        showStatus = "Returning Series",
        showYear = "2016",
        episodeId = 301,
        episodeName = "Chapter One: The Vanishing of Will Byers",
        seasonId = 30,
        seasonNumber = 1,
        episodeNumber = 1,
        runtime = 50,
        overview = "On his way home from a friend's house, young Will sees something terrifying.",
        firstAired = null,
        seasonCount = 4,
        episodeCount = 34,
        watchedCount = 0,
        totalCount = 34,
        formattedEpisodeNumber = "S01E01",
        remainingEpisodes = 34,
        formattedRuntime = "50m",
        contentDescription = "Stranger Things, S01E01, Chapter One: The Vanishing of Will Byers, 0 of 34 episodes watched, 28 hours 20 minutes left",
        timeLeft = "28h 20m left",
    ),
).toImmutableList()
