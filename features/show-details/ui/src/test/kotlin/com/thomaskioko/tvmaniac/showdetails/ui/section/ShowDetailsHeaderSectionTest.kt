package com.thomaskioko.tvmaniac.showdetails.ui.section

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalHeaderMotionEnabled
import com.thomaskioko.tvmaniac.showdetails.ui.previewHeaderState
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.After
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

    private var pageColor = Color.Unspecified

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should end the logo area at the logo line given a wide window`() {
        composeTestRule.setContent {
            TvManiacTheme { ShowDetailsHeaderSection(state = previewHeaderState, onAction = {}) }
        }

        val logoArea = composeTestRule.onNodeWithTag(ShowDetailsTestTags.SHOW_DETAILS_TITLE_TEST_TAG).getUnclippedBoundsInRoot()

        logoArea.bottom.value shouldBe (LOGO_LINE plusOrMinus 1f)
        logoArea.top.value shouldBeGreaterThanOrEqual 0f
    }

    @Test
    fun `should move the header image given the setting is on`() {
        showHeader(isMotionEnabled = true)

        hasMovingImage() shouldBe true
    }

    @Test
    fun `should show a still header image given the setting is off`() {
        showHeader(isMotionEnabled = false)

        hasMovingImage() shouldBe false
        topColor() shouldBe Color.Blue
    }

    @Test
    fun `should show a still header image given the device has animations off`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

        showHeader(isMotionEnabled = true)

        hasMovingImage() shouldBe false
        topColor() shouldBe Color.Blue
    }

    @Test
    fun `should show a placeholder given a still header with no image`() {
        showHeader(isMotionEnabled = false, imageUrl = null)

        topColor() shouldNotBe pageColor
    }

    @Test
    fun `should show a placeholder given a still header whose image fails`() {
        showHeader(isMotionEnabled = false, isImageFailing = true)

        topColor() shouldNotBe pageColor
    }

    @Test
    fun `should stop the header image given animations are turned off while the page is open`() {
        showHeader(isMotionEnabled = true)

        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        focusWindow(false)
        focusWindow(true)

        hasMovingImage() shouldBe false
    }

    @Test
    fun `should not announce a genre as something that acts given a header with genres`() {
        showHeader(isMotionEnabled = false)

        previewHeaderState.genres.forEach { genre ->
            composeTestRule.onNodeWithText(genre)
                .assertHasNoClickAction()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
        }
    }

    private fun showHeader(isMotionEnabled: Boolean, imageUrl: String? = IMAGE_URL, isImageFailing: Boolean = false) {
        showImage(Color.Blue, isImageFailing)
        composeTestRule.setContent {
            TvManiacTheme {
                pageColor = MaterialTheme.colorScheme.background
                CompositionLocalProvider(LocalHeaderMotionEnabled provides isMotionEnabled) {
                    ShowDetailsHeaderSection(state = previewHeaderState.copy(headerImageUrl = imageUrl), onAction = {})
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun focusWindow(hasFocus: Boolean) {
        val dispatch = ViewTreeObserver::class.java
            .getDeclaredMethod("dispatchOnWindowFocusChange", Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }
        composeTestRule.runOnUiThread { dispatch.invoke(composeTestRule.activity.window.decorView.viewTreeObserver, hasFocus) }
        composeTestRule.waitForIdle()
    }

    private fun showImage(color: Color, isFailing: Boolean) {
        val resources = composeTestRule.activity.resources
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toArgb()) }
        Coil.setImageLoader(
            ImageLoader.Builder(composeTestRule.activity)
                .components {
                    add(
                        Interceptor {
                            if (isFailing) {
                                ErrorResult(null, it.request, IllegalStateException())
                            } else {
                                SuccessResult(BitmapDrawable(resources, bitmap), it.request, DataSource.MEMORY)
                            }
                        },
                    )
                }
                .build(),
        )
    }

    private fun topColor(): Color {
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        return Color(bitmap.getPixel(bitmap.width / 2, 1))
    }

    private fun hasMovingImage(): Boolean = composeTestRule.activity.window.decorView.containsMovingImage()

    private fun View.containsMovingImage(): Boolean =
        javaClass.simpleName == "KenBurnsView" ||
            this is ViewGroup && (0 until childCount).any { getChildAt(it).containsMovingImage() }

    private companion object {
        private const val IMAGE_URL = "https://image.test/image.jpg"
        private const val LOGO_LINE = 274f * 0.76f
    }
}
