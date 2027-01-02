package com.thomaskioko.tvmaniac.compose.roborazzi

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil.Coil
import com.thomaskioko.tvmaniac.compose.components.BadgeEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.CompactEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.DetailedEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ProgressEpisodeRow
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.components.showAsEveryImage
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import kotlinx.collections.immutable.persistentListOf
import org.junit.After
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

    @After
    fun tearDown() {
        Coil.reset()
    }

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
    fun compactEpisodeCardNotAiredDays() {
        capture("CompactEpisodeCard_NotAiredDays") { CompactCard(hasAired = false, daysUntilAir = 7) }
    }

    @Test
    fun compactEpisodeCardShowName() {
        capture("CompactEpisodeCard_ShowName") { CompactCard(showName = "The Walking Dead: Daryl Dixon") }
    }

    @Test
    fun detailedEpisodeCardNext() {
        captureDetailed("DetailedEpisodeCard_Next") { DetailedCard() }
    }

    @Test
    fun detailedEpisodeCardWatched() {
        captureDetailed("DetailedEpisodeCard_Watched") { DetailedCard(badge = "Watched", isWatched = true) }
    }

    @Test
    fun detailedEpisodeCardNoBadge() {
        captureDetailed("DetailedEpisodeCard_NoBadge") { DetailedCard(badge = null) }
    }

    @Test
    fun detailedEpisodeCardNotAiredDays() {
        captureDetailed("DetailedEpisodeCard_NotAiredDays") { DetailedCard(badge = null, hasAired = false, daysUntilAir = 7) }
    }

    @Test
    fun detailedEpisodeCardNotAiredUnknownDate() {
        captureDetailed("DetailedEpisodeCard_NotAiredTbd") { DetailedCard(badge = null, hasAired = false, airDate = null) }
    }

    @Test
    fun detailedEpisodeCardNoImage() {
        captureDetailed("DetailedEpisodeCard_NoImage") { DetailedCard(imageUrl = null) }
    }

    @Test
    fun detailedEpisodeCardNoDetails() {
        captureDetailed("DetailedEpisodeCard_NoDetails") {
            DetailedCard(overview = null, airDate = null, runtime = null, rating = null)
        }
    }

    @Test
    fun detailedEpisodeCardShowName() {
        captureDetailed("DetailedEpisodeCard_ShowName") { DetailedCard(badge = null, showName = "The Walking Dead: Daryl Dixon") }
    }

    @Test
    fun detailedEpisodeCardLargeText() {
        captureDetailed("DetailedEpisodeCard_LargeText") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                DetailedCard(badge = "Watched", isWatched = true)
            }
        }
    }

    @Test
    fun detailedEpisodeCardSaving() {
        captureDetailed("DetailedEpisodeCard_Saving") { DetailedCard(badge = null, isWatched = true, isUpdating = true) }
    }

    @Test
    fun detailedEpisodeCardHideSpoilers() {
        captureDetailed("DetailedEpisodeCard_HideSpoilers") {
            CompositionLocalProvider(LocalBlurUnwatchedEnabled provides true) { DetailedCard() }
        }
    }

    @Test
    fun posterEpisodeCardNotAiredUnknownDate() {
        capture("PosterEpisodeCard_NotAiredTbd") {
            Box {
                PosterEpisodeCard(
                    title = "Solitude",
                    episodeNumber = "S01 | E05",
                    imageUrl = null,
                    runtime = null,
                    testTag = "",
                    onClick = {},
                    onLongClick = {},
                    hasAired = false,
                )
            }
        }
    }

    @Test
    fun posterEpisodeCard() {
        capture("PosterEpisodeCard") {
            Box {
                PosterEpisodeCard(
                    title = "The Walking Dead: Daryl Dixon",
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
    fun progressEpisodeRowNewSeason() {
        capture("ProgressEpisodeRow_NewSeason") { ProgressRow(newSeasonLabel = "New Season") }
    }

    @Test
    fun progressEpisodeRowNotStarted() {
        capture("ProgressEpisodeRow_NotStarted") { ProgressRow(watchedCount = 0L, showProgressBar = false) }
    }

    @Test
    fun progressEpisodeRowNoTitle() {
        capture("ProgressEpisodeRow_NoTitle") { ProgressRow(episodeTitle = null) }
    }

    @Test
    fun progressEpisodeRowLargeText() {
        capture("ProgressEpisodeRow_LargeText") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                ProgressRow(newSeasonLabel = "New Season")
            }
        }
    }

    @Test
    fun progressEpisodeRowGermanSmallPhone() {
        capture("ProgressEpisodeRow_GermanSmallPhone") {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.width(320.dp)) {
                    ProgressRow(newSeasonLabel = "Neue Staffel", watchedCount = 186L, totalCount = 456L, timeLeft = "Noch 117h 38m")
                }
            }
        }
    }

    @Test
    fun progressEpisodeRowPoster() {
        captureDetailed("ProgressEpisodeRow_Poster") {
            CompositionLocalProvider(LocalBlurUnwatchedEnabled provides true) { ProgressRow(imageUrl = "/poster.jpg") }
        }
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

    private fun captureDetailed(name: String, content: @Composable () -> Unit) {
        showAsEveryImage(composeTestRule.activity) { IMAGE_COLOR }
        capture(name) {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                Box(modifier = Modifier.padding(TvManiacSpacing.medium)) { content() }
            }
        }
    }

    @Composable
    private fun DetailedCard(
        imageUrl: String? = "/still.jpg",
        showName: String? = null,
        badge: String? = "Up Next",
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        daysUntilAir: Int? = null,
        airDate: String? = "Nov 19, 2026",
        overview: String? = "Determined to find answers, Jonah pieces together a chilling theory about Jurek's true motive.",
        runtime: String? = "54m",
        rating: Double? = 7.5,
        isUpdating: Boolean = false,
    ) {
        DetailedEpisodeCard(
            imageUrl = imageUrl,
            episodeNumber = "S01 | E05",
            episodeTitle = "Solitude",
            overview = overview,
            isWatched = isWatched,
            hasAired = hasAired,
            daysUntilAir = daysUntilAir,
            testTag = "",
            markWatchedTestTag = "",
            menuButtonTestTag = "",
            onClick = {},
            onMarkWatched = {},
            showName = showName,
            badge = badge,
            airDate = airDate,
            runtime = runtime,
            rating = rating,
            isUpdating = isUpdating,
            onMenuClick = {},
        )
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground { content() }
        }
    }

    @Composable
    private fun CompactCard(
        isWatched: Boolean = false,
        hasAired: Boolean = true,
        watchedLabel: String? = null,
        showName: String? = null,
        daysUntilAir: Int? = null,
    ) {
        CompactEpisodeCard(
            episodeId = 2L,
            episodeNumber = "S01 | E02",
            episodeTitle = "Glorious Purpose",
            imageUrl = null,
            isWatched = isWatched,
            hasAired = hasAired,
            daysUntilAir = daysUntilAir,
            watchedLabel = watchedLabel,
            menuItems = persistentListOf(),
            testTag = "",
            markWatchedTestTag = "",
            onClick = {},
            onMarkWatched = {},
            showName = showName,
        )
    }

    @Composable
    private fun ProgressRow(
        watchedLabel: String? = null,
        newSeasonLabel: String? = null,
        episodeTitle: String? = "L'âme Perdue",
        imageUrl: String? = null,
        watchedCount: Long = 3L,
        totalCount: Long = 10L,
        showProgressBar: Boolean = true,
        timeLeft: String = "5h 15m left",
    ) {
        ProgressEpisodeRow(
            episodeId = 2L,
            showName = "The Walking Dead: Daryl Dixon",
            episodeNumber = "S02E01",
            remainingEpisodes = totalCount - watchedCount,
            runtime = "1h 16m",
            episodeTitle = episodeTitle,
            imageUrl = imageUrl,
            watchedCount = watchedCount,
            totalCount = totalCount,
            showProgressBar = showProgressBar,
            timeLeft = timeLeft,
            newSeasonLabel = newSeasonLabel,
            contentDescription = "",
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
        const val IMAGE_COLOR = 0xFF5F7F8F.toInt()
    }
}

@Composable
private fun French(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.FRENCH) }
    CompositionLocalProvider(LocalContext provides context.createConfigurationContext(configuration), content = content)
}
