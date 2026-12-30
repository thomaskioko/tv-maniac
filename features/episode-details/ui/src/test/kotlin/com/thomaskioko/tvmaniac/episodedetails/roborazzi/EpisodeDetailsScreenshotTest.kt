package com.thomaskioko.tvmaniac.episodedetails.roborazzi

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ImageResult
import coil.request.SuccessResult
import coil.size.pxOrElse
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.RoborazziOptions.RecordOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsState
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePickerState
import com.thomaskioko.tvmaniac.episodedetails.ui.EpisodeDetailsContent
import com.thomaskioko.tvmaniac.episodedetails.ui.EpisodePickerContent
import com.thomaskioko.tvmaniac.episodedetails.ui.previewEpisode
import com.thomaskioko.tvmaniac.episodedetails.ui.previewErrorPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewErrorState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewErrorWithoutEpisodeState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewErrorWithoutPagesState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewImagesPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewInlineErrorState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLabels
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLastEpisodeState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLoadingPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewLoadingState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewNoCreditsState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewOtherSeasonPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewPages
import com.thomaskioko.tvmaniac.episodedetails.ui.previewPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewPickerEpisodes
import com.thomaskioko.tvmaniac.episodedetails.ui.previewSavingState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewSeasonListPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewState
import com.thomaskioko.tvmaniac.episodedetails.ui.previewUnairedPicker
import com.thomaskioko.tvmaniac.episodedetails.ui.previewWatchedState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

private const val TALL_PHONE = "w412dp-h1500dp-420dpi"
private const val LARGE_TEXT_TALL_PHONE = "w412dp-h2000dp-420dpi"
private const val SETTLE_MILLIS = 600L
private const val PAINTED_WIDTH = 640

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = TALL_PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class EpisodeDetailsScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun showPaintedImages() {
        Coil.setImageLoader(ImageLoader.Builder(composeTestRule.activity).components { add(PaintedImages) }.build())
    }

    @After
    fun resetImages() {
        Coil.reset()
    }

    @Test
    fun episodeDetailsLoading() {
        captureOnDevice("EpisodeDetailsLoading", previewLoadingState)
    }

    @Test
    fun episodeDetailsError() {
        captureOnDevice("EpisodeDetailsError", previewErrorState)
    }

    @Test
    fun episodeDetailsErrorOverSavedData() {
        captureWholeScreen("EpisodeDetailsErrorOverSavedData", previewInlineErrorState)
    }

    @Test
    fun episodeDetailsErrorWithoutEpisode() {
        captureWholeScreen("EpisodeDetailsErrorWithoutEpisode", previewErrorWithoutEpisodeState)
    }

    @Test
    fun episodeDetailsErrorWithoutImages() {
        captureWholeScreen("EpisodeDetailsErrorWithoutImages", previewErrorWithoutPagesState)
    }

    @Test
    fun episodeDetailsSaving() {
        composeTestRule.mainClock.autoAdvance = false

        captureWholeScreen("EpisodeDetailsSaving", previewSavingState)
    }

    @Test
    fun episodeDetailsUnwatched() {
        captureWholeScreen("EpisodeDetailsUnwatched", previewState)
    }

    @Test
    fun episodeDetailsWatchedTwice() {
        captureWholeScreen("EpisodeDetailsWatchedTwice", previewWatchedState)
    }

    @Test
    fun episodeDetailsSwipeMiddle() {
        val state = previewWatchedState.copy(
            episodes = previewPages
                .map { page ->
                    val info = previewEpisode.copy(isWatched = true, toggleLabel = "Mark unwatched")
                    page.copy(
                        info = if (page.id == 3L) info.copy(code = "S02E03", title = "Finally Got the Name Right") else info,
                    )
                }
                .toImmutableList(),
        )

        captureWholeScreen(name = "EpisodeDetailsSwipeMiddle", state = state, beforeCapture = { dragTowardsTheNextPage(0.5f) })
    }

    @Test
    fun episodeDetailsLoadingFromPage() {
        val state = previewState.copy(
            episodes = previewPages.map { if (it.id == 2L) it.copy(info = previewEpisode) else it }.toImmutableList(),
            episode = null,
            cast = persistentListOf(),
            crew = persistentListOf(),
        )

        captureWholeScreen("EpisodeDetailsLoadingFromPage", state)
    }

    @Test
    fun episodeDetailsSwipeAfterLoadError() {
        val state = previewErrorWithoutEpisodeState.copy(
            episodes = previewPages.map { if (it.id == 3L) it.copy(info = previewEpisode) else it }.toImmutableList(),
        )

        captureWholeScreen(name = "EpisodeDetailsSwipeAfterLoadError", state = state, beforeCapture = { dragTowardsTheNextPage(0.75f) })
    }

    @Test
    fun episodeDetailsNoCreditsNoImage() {
        captureWholeScreen("EpisodeDetailsNoCreditsNoImage", previewNoCreditsState)
    }

    @Test
    fun episodeDetailsLastEpisode() {
        captureWholeScreen("EpisodeDetailsLastEpisode", previewLastEpisodeState)
    }

    @Test
    fun episodeDetailsNextEpisodeLoading() {
        captureWholeScreen("EpisodeDetailsNextEpisodeLoading", previewState.copy(selectedEpisodeId = 3, episode = null))
    }

    @Config(qualifiers = LARGE_TEXT_TALL_PHONE)
    @Test
    fun episodeDetailsLargeText() {
        captureWholeScreen(
            name = "EpisodeDetailsLargeText",
            state = previewWatchedState.copy(
                showName = "The Lord of the Rings: The Rings of Power",
                adjacentSeason = previewLastEpisodeState.adjacentSeason,
            ),
            fontScale = 2f,
        )
    }

    @Test
    fun episodePickerNumbers() {
        capturePicker("EpisodePickerNumbers", previewPicker)
    }

    @Test
    fun episodePickerImages() {
        capturePicker("EpisodePickerImages", previewImagesPicker)
    }

    @Test
    fun episodePickerSeasonList() {
        capturePicker("EpisodePickerSeasonList", previewSeasonListPicker)
    }

    @Test
    fun episodePickerLoading() {
        composeTestRule.mainClock.autoAdvance = false

        capturePicker("EpisodePickerLoading", previewLoadingPicker)
    }

    @Test
    fun episodePickerError() {
        capturePicker("EpisodePickerError", previewErrorPicker)
    }

    @Test
    fun episodePickerUnaired() {
        capturePicker("EpisodePickerUnaired", previewUnairedPicker)
    }

    @Test
    fun episodePickerOtherSeason() {
        capturePicker("EpisodePickerOtherSeason", previewOtherSeasonPicker)
    }

    @Config(qualifiers = LARGE_TEXT_TALL_PHONE)
    @Test
    fun episodePickerLargeText() {
        capturePicker(
            name = "EpisodePickerLargeText",
            picker = previewPicker.copy(episodes = previewPickerEpisodes(count = 120, current = 108)),
            fontScale = 2f,
        )
    }

    private fun captureOnDevice(name: String, state: EpisodeDetailsState) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground {
                EpisodeDetailsContent(state = state, onAction = {})
            }
        }
    }

    private fun dragTowardsTheNextPage(pages: Float) {
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.IMAGE_PAGER_TEST_TAG).performTouchInput {
            down(center)
            moveBy(Offset(-(viewConfiguration.touchSlop + (width - 40.dp.toPx()) * pages), 0f))
        }
    }

    private fun captureWholeScreen(
        name: String,
        state: EpisodeDetailsState,
        fontScale: Float = 1f,
        beforeCapture: () -> Unit = {},
    ) {
        capture(name = name, fontScale = fontScale, node = { composeTestRule.onRoot() }, beforeCapture = beforeCapture) {
            TvManiacBackground {
                EpisodeDetailsContent(state = state, onAction = {})
            }
        }
    }

    private fun capturePicker(
        name: String,
        picker: EpisodePickerState,
        fontScale: Float = 1f,
    ) {
        capture(name = name, fontScale = fontScale, node = { composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.PICKER_TEST_TAG) }) {
            Surface(color = BottomSheetDefaults.ContainerColor) {
                EpisodePickerContent(
                    picker = picker,
                    labels = previewLabels,
                    selectedEpisodeId = 2,
                    isSelectedWatched = false,
                    onAction = {},
                )
            }
        }
    }

    private fun capture(
        name: String,
        fontScale: Float,
        node: () -> SemanticsNodeInteraction,
        beforeCapture: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        var appTheme by mutableStateOf(Theme.DARK_THEME)
        composeTestRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                TvManiacTheme(appTheme = appTheme, content = content)
            }
        }

        beforeCapture()

        listOf(Theme.DARK_THEME to "dark", Theme.LIGHT_THEME to "light").forEach { (theme, suffix) ->
            appTheme = theme
            composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
            composeTestRule.waitForIdle()
            node().captureRoboImage(
                "src/test/screenshots/${name}_$suffix.png",
                roborazziOptions = RoborazziOptions(
                    compareOptions = CompareOptions(changeThreshold = 0.01f),
                    recordOptions = RecordOptions(resizeScale = 0.5),
                ),
            )
        }
    }
}

private object PaintedImages : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val width = chain.size.width.pxOrElse { PAINTED_WIDTH }.coerceAtMost(PAINTED_WIDTH)
        val height = width * 9 / 16
        val bitmap = createBitmap(width, height)
        val hue = chain.request.data.hashCode().mod(360).toFloat()
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            Color.HSVToColor(floatArrayOf(hue, 0.3f, 0.95f)),
            Color.HSVToColor(floatArrayOf((hue + 90f) % 360f, 0.7f, 0.35f)),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = Color.HSVToColor(floatArrayOf((hue + 180f) % 360f, 0.6f, 0.7f))
        canvas.drawCircle(width * 0.6f, height * 0.45f, height * 0.3f, paint)

        return SuccessResult(
            drawable = bitmap.toDrawable(Resources.getSystem()),
            request = chain.request,
            dataSource = DataSource.MEMORY,
        )
    }
}
