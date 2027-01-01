package com.thomaskioko.tvmaniac.seasondetails.roborrazi

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.core.theme.api.PageTintPicker
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDetailsModel
import com.thomaskioko.tvmaniac.seasondetails.presenter.SeasonDialogState
import com.thomaskioko.tvmaniac.seasondetails.ui.SeasonDetailsScreen
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsEpisodesError
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsLoaded
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsRated
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsUnaired
import com.thomaskioko.tvmaniac.seasondetails.ui.seasonDetailsWithCast
import io.kotest.matchers.shouldBe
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

    @Test
    fun `should show the loading indicator given a season that is loading`() {
        composeTestRule.captureMultiDevice("SeasonDetailsLoadingState") {
            TvManiacBackground {
                SeasonDetailsScreen(
                    state = SeasonDetailsModel.Empty.copy(isSeasonDetailsUpdating = true),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun `should tint the page given a season image`() {
        showPlainImage()
        composeTestRule.captureMultiDevice(
            name = "SeasonDetailsTinted",
            beforeCapture = ::waitForTint,
        ) {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                TvManiacBackground {
                    SeasonDetailsScreen(
                        state = seasonDetailsLoaded.copy(imageUrl = SEASON_URL),
                        onAction = {},
                    )
                }
            }
        }
    }

    @Test
    fun `should keep the gallery in the theme given a tinted season`() {
        showPlainImage()
        var imageUrl by mutableStateOf<String?>(null)
        var dialogState by mutableStateOf<SeasonDialogState>(SeasonDialogState.Hidden)
        fun openGallery() = run {
            dialogState = SeasonDialogState.Gallery
            composeTestRule.waitForIdle()
            composeTestRule.onRoot().captureToImage().asAndroidBitmap().withoutRoundedCorners()
        }

        composeTestRule.captureMultiDevice(
            name = "SeasonDetailsTintedGallery",
            beforeCapture = { theme ->
                dialogState = SeasonDialogState.Hidden
                imageUrl = null
                val galleryWithoutTint = openGallery()

                dialogState = SeasonDialogState.Hidden
                imageUrl = SEASON_URL
                waitForTint(theme)

                openGallery().sameAs(galleryWithoutTint) shouldBe true
            },
        ) {
            CompositionLocalProvider(LocalInspectionMode provides false) {
                TvManiacBackground {
                    SeasonDetailsScreen(
                        state = seasonDetailsLoaded.copy(imageUrl = imageUrl, dialogState = dialogState),
                        onAction = {},
                    )
                }
            }
        }
    }

    private fun waitForTint(theme: Theme) {
        val tint = checkNotNull(PageTintPicker.pick(intArrayOf(SEASON_COLOR), theme.isDark))
        composeTestRule.waitUntil(TINT_TIMEOUT) { pageCornerColor() == Color(tint.background) }
        composeTestRule.waitForIdle()
    }

    private fun Bitmap.withoutRoundedCorners() =
        Bitmap.createBitmap(this, CORNER_INSET, CORNER_INSET, width - 2 * CORNER_INSET, height - 2 * CORNER_INSET)

    private fun pageCornerColor(): Color {
        val pixels = composeTestRule.onRoot().captureToImage().toPixelMap()
        return pixels[0, pixels.height - 1]
    }

    private fun showPlainImage() {
        val context = composeTestRule.activity
        val image = Bitmap.createBitmap(270, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(SEASON_COLOR) }
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(
                        Interceptor { chain ->
                            if (chain.request.data == SEASON_URL) {
                                SuccessResult(BitmapDrawable(context.resources, image), chain.request, DataSource.MEMORY_CACHE)
                            } else {
                                chain.proceed(chain.request)
                            }
                        },
                    )
                }
                .build(),
        )
    }

    private companion object {
        private const val SEASON_URL = "https://image.test/season.jpg"
        private const val SEASON_COLOR = 0xFF2E6F8E.toInt()
        private const val TINT_TIMEOUT = 5_000L
        private const val CORNER_INSET = 32
    }
}
