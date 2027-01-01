package com.thomaskioko.tvmaniac.seasondetails.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_show_poster
import com.thomaskioko.tvmaniac.i18n.cd_show_poster_image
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
class SeasonDetailsHeaderTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var imageUrl by mutableStateOf<String?>(null)

    @Test
    fun `should name the season once given the header shows`() {
        showScreen()
        val name = seasonDetailsLoaded.seasonName
        val mentionsSeason = hasText(name, substring = true) or hasContentDescription(name, substring = true)

        composeTestRule.onAllNodes(mentionsSeason)
            .assertCountEquals(1)
            .onFirst()
            .assertContentDescriptionEquals(composeTestRule.activity.getString(MR.strings.cd_show_poster_image.resourceId, name))
    }

    @Test
    fun `should call the image a poster given a season with no name`() {
        showScreen(seasonName = "")
        val poster = composeTestRule.activity.getString(MR.strings.cd_show_poster.resourceId)

        composeTestRule.onAllNodes(hasContentDescription(poster, substring = true))
            .assertCountEquals(1)
            .onFirst()
            .assertContentDescriptionEquals(poster)
    }

    @Test
    fun `should fade the header the same given an empty image address as given none`() {
        showScreen()
        val withoutAddress = captureScreen()

        imageUrl = ""
        composeTestRule.waitForIdle()

        captureScreen().sameAs(withoutAddress) shouldBe true
    }

    private fun showScreen(seasonName: String = seasonDetailsLoaded.seasonName) {
        composeTestRule.setContent {
            TvManiacTheme {
                SeasonDetailsScreen(state = seasonDetailsLoaded.copy(imageUrl = imageUrl, seasonName = seasonName), onAction = {})
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun captureScreen() = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
}
