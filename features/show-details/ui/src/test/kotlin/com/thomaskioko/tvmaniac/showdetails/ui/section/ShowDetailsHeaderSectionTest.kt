package com.thomaskioko.tvmaniac.showdetails.ui.section

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w914dp-h411dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class ShowDetailsHeaderSectionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `should end the logo area at the logo line given a wide window`() {
        composeTestRule.setContent {
            TvManiacTheme { ShowDetailsHeaderSection(state = previewHeaderState, onAction = {}) }
        }

        val logoArea = composeTestRule.onNodeWithTag(ShowDetailsTestTags.SHOW_DETAILS_TITLE_TEST_TAG).getUnclippedBoundsInRoot()

        logoArea.bottom.value shouldBe (LOGO_LINE plusOrMinus 1f)
        logoArea.top.value shouldBeGreaterThanOrEqual 0f
    }

    private companion object {
        private const val LOGO_LINE = 274f * 0.76f
    }
}
