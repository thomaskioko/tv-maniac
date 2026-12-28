package com.thomaskioko.tvmaniac.ratingsheet.roborrazi

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.ratingsheet.presenter.RatingSheetState
import com.thomaskioko.tvmaniac.ratingsheet.ui.RatingSheetContent
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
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
class RatingSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun ratingSheetUnrated() {
        composeTestRule.captureMultiDevice("RatingSheetUnrated") {
            TvManiacBackground {
                RatingSheetContent(
                    state = ratingSheetState(title = "Lioness", subtitle = "2023", posterUrl = "/lioness.jpg", userRating = null),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun ratingSheetRated() {
        composeTestRule.captureMultiDevice("RatingSheetRated") {
            TvManiacBackground {
                RatingSheetContent(
                    state = ratingSheetState(
                        title = "Sacrificial Soldiers",
                        subtitle = "Lioness • S1E1",
                        backdropUrl = "/sacrificial-soldiers.jpg",
                        userRating = 8,
                    ),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun ratingSheetSeasonRated() {
        composeTestRule.captureMultiDevice("RatingSheetSeasonRated") {
            TvManiacBackground {
                RatingSheetContent(
                    state = ratingSheetState(title = "Season 1", subtitle = "Lioness", posterUrl = "/season-1.jpg", userRating = 7),
                    onAction = {},
                )
            }
        }
    }

    @Test
    fun ratingSheetUnwatchedEpisodeWithSpoilersHidden() {
        captureWithImage("RatingSheetUnwatchedEpisodeSpoilersHidden", unwatchedEpisode, hidesSpoilers = true)
    }

    @Test
    fun ratingSheetUnwatchedEpisodeWithSpoilersShown() {
        captureWithImage("RatingSheetUnwatchedEpisodeSpoilersShown", unwatchedEpisode, hidesSpoilers = false)
    }

    @Test
    fun ratingSheetWatchedEpisodeWithSpoilersHidden() {
        captureWithImage(
            name = "RatingSheetWatchedEpisodeSpoilersHidden",
            state = unwatchedEpisode.copy(showsUnwatchedEpisode = false),
            hidesSpoilers = true,
        )
    }

    @Test
    fun ratingSheetPosterWithSpoilersHidden() {
        captureWithImage(
            name = "RatingSheetPosterSpoilersHidden",
            state = ratingSheetState(title = "Lioness", subtitle = "2023", posterUrl = "/lioness.jpg", userRating = null),
            hidesSpoilers = true,
        )
    }

    private val unwatchedEpisode = ratingSheetState(
        title = "Sacrificial Soldiers",
        subtitle = "Lioness • S1E1",
        backdropUrl = "/sacrificial-soldiers.jpg",
        userRating = null,
    ).copy(showsUnwatchedEpisode = true)

    private fun captureWithImage(name: String, state: RatingSheetState, hidesSpoilers: Boolean) {
        showStripesAsImages()
        composeTestRule.captureMultiDevice(name) {
            CompositionLocalProvider(LocalInspectionMode provides false, LocalBlurUnwatchedEnabled provides hidesSpoilers) {
                TvManiacBackground {
                    RatingSheetContent(state = state, onAction = {})
                }
            }
        }
    }

    private fun showStripesAsImages() {
        val context = composeTestRule.activity
        val stripes = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) for (y in 0 until height) setPixel(x, y, if (x / 20 % 2 == 0) Color.RED else Color.WHITE)
        }
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(
                        Interceptor { chain ->
                            SuccessResult(BitmapDrawable(context.resources, stripes), chain.request, DataSource.MEMORY)
                        },
                    )
                }
                .build(),
        )
    }

    private fun ratingSheetState(
        title: String,
        subtitle: String?,
        userRating: Int?,
        posterUrl: String? = null,
        backdropUrl: String? = null,
    ) = RatingSheetState(
        headerLabel = "You're rating",
        title = title,
        subtitle = subtitle,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        scoreLabel = "Your rating",
        removeRatingLabel = "Remove rating",
        userRating = userRating,
    )
}
