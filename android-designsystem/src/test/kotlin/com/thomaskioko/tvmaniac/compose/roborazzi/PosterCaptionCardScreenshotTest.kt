package com.thomaskioko.tvmaniac.compose.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.PosterCaptionCard
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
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
internal class PosterCaptionCardScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun posterCaptionCard() {
        composeTestRule.captureMultiDevice("PosterCaptionCard") {
            TvManiacBackground { Cards() }
        }
    }

    @Test
    fun posterCaptionCardLargeText() {
        composeTestRule.captureMultiDevice("PosterCaptionCard_LargeText") {
            TvManiacBackground {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                    Cards()
                }
            }
        }
    }

    @Composable
    private fun Cards() {
        Row(
            modifier = Modifier.padding(TvManiacSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            PosterCaptionCard(imageUrl = null, title = "Loki", onClick = {}, score = 8.2)
            PosterCaptionCard(
                imageUrl = null,
                title = "Star Wars: Maul - Shadow Lord and the Long Way Home",
                onClick = {},
                score = 7.5,
                isInLibrary = true,
            )
            PosterCaptionCard(imageUrl = null, title = "No Score", onClick = {})
        }
    }
}
