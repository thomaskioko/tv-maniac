package com.thomaskioko.tvmaniac.sectionbrowse.roborazzi

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.SectionBrowseState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.SectionBrowseScreen
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseContentState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseEmptyState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseGenresErrorState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseGenresLoadingState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseMonthErrorState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseMonthsEmptyState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseMonthsLoadingState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseMonthsState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowsePageErrorState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseRowErrorState
import com.thomaskioko.tvmaniac.sectionbrowse.ui.sectionBrowseRowsLoadingState
import com.thomaskioko.tvmaniac.testtags.sectionbrowse.SectionBrowseTestTags
import org.junit.After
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
class SectionBrowseScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun resetImages() {
        Coil.reset()
    }

    @Test
    fun sectionBrowseContentState() {
        showHeaderImage()
        composeTestRule.captureMultiDevice("SectionBrowseContentState") {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                TvManiacBackground {
                    SectionBrowseScreen(state = sectionBrowseContentState.copy(headerImageUrl = HEADER_URL), onAction = {})
                }
            }
        }
    }

    @Test
    fun sectionBrowseGenresLoadingState() = capture("SectionBrowseGenresLoadingState", sectionBrowseGenresLoadingState)

    @Test
    fun sectionBrowseRowsLoadingState() = capture("SectionBrowseRowsLoadingState", sectionBrowseRowsLoadingState)

    @Test
    fun sectionBrowseRowErrorState() = capture("SectionBrowseRowErrorState", sectionBrowseRowErrorState)

    @Test
    fun sectionBrowseGenresErrorState() = capture("SectionBrowseGenresErrorState", sectionBrowseGenresErrorState)

    @Test
    fun sectionBrowsePageErrorState() = capture("SectionBrowsePageErrorState", sectionBrowsePageErrorState)

    @Test
    fun sectionBrowseEmptyState() = capture("SectionBrowseEmptyState", sectionBrowseEmptyState)

    @Test
    fun sectionBrowseMonthsState() = capture("SectionBrowseMonthsState", sectionBrowseMonthsState)

    @Test
    fun sectionBrowseMonthsLoadingState() = capture("SectionBrowseMonthsLoadingState", sectionBrowseMonthsLoadingState)

    @Test
    fun sectionBrowseMonthErrorState() = capture("SectionBrowseMonthErrorState", sectionBrowseMonthErrorState)

    @Test
    fun sectionBrowseMonthsEmptyState() = capture("SectionBrowseMonthsEmptyState", sectionBrowseMonthsEmptyState)

    @Test
    fun sectionBrowseMessageState() = capture(
        name = "SectionBrowseMessageState",
        state = sectionBrowseContentState.copy(message = UiMessage(message = "Couldn't refresh shows.")),
    )

    @Test
    fun sectionBrowseRefreshingState() =
        capture("SectionBrowseRefreshingState", sectionBrowseContentState.copy(isRefreshing = true))

    @Test
    fun sectionBrowseScrolledState() {
        composeTestRule.captureMultiDevice(
            name = "SectionBrowseScrolledState",
            beforeCapture = {
                composeTestRule.onNodeWithTag(SectionBrowseTestTags.chip("genre:action")).performSemanticsAction(SemanticsActions.OnClick)
                composeTestRule.waitForIdle()
            },
        ) {
            TvManiacBackground { SectionBrowseScreen(state = sectionBrowseContentState, onAction = {}) }
        }
    }

    @Test
    fun sectionBrowseLargeText() {
        composeTestRule.captureMultiDevice("SectionBrowseLargeText") {
            TvManiacBackground {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                    SectionBrowseScreen(state = sectionBrowseContentState, onAction = {})
                }
            }
        }
    }

    private fun capture(name: String, state: SectionBrowseState) {
        composeTestRule.captureMultiDevice(name) {
            TvManiacBackground { SectionBrowseScreen(state = state, onAction = {}) }
        }
    }

    private fun showHeaderImage() {
        val context = composeTestRule.activity
        val image = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply { eraseColor(HEADER_COLOR) }
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(
                        Interceptor { chain ->
                            if (chain.request.data == HEADER_URL) {
                                SuccessResult(BitmapDrawable(context.resources, image), chain.request, DataSource.MEMORY_CACHE)
                            } else {
                                ErrorResult(null, chain.request, IllegalStateException("No image"))
                            }
                        },
                    )
                }
                .build(),
        )
    }

    private companion object {
        private const val HEADER_URL = "https://image.test/header.jpg"
        private const val HEADER_COLOR = 0xFF2E6F8E.toInt()
    }
}
