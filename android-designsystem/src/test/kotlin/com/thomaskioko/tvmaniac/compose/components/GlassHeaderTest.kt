package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import coil.Coil
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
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
internal class GlassHeaderTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should show the image of the header given no other value`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent { GlassHeader(imageUrl = IMAGE_URL, modifier = Modifier.testTag(HEADER_TAG)) }

        header().colorAt(0.2f) shouldBe Color.Blue
    }

    @Test
    fun `should show the image slot and the content slot given both`() {
        setContent {
            GlassHeader(
                imageUrl = null,
                image = { Text("Moving image") },
                content = { Text("Overview") },
            )
        }

        composeTestRule.onNodeWithText("Moving image").assertIsDisplayed()
        composeTestRule.onNodeWithText("Overview").assertIsDisplayed()
    }

    @Test
    fun `should fade the image into the page color given a page color`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent {
            GlassHeader(imageUrl = IMAGE_URL, modifier = headerOf400(), pageColor = Color.Red)
        }

        header().colorAt(0.2f) shouldBe Color.Blue
        assertImageOverPageColor(heightShare = 0.65f)
        header().colorAt(0.98f) shouldBe Color.Red
    }

    @Test
    fun `should fade the image slot given the screen draws it`() {
        setContent {
            GlassHeader(
                imageUrl = null,
                modifier = headerOf400(),
                pageColor = Color.Red,
                image = { Box(Modifier.fillMaxSize().background(Color.Green)) },
            )
        }

        header().colorAt(0.2f) shouldBe Color.Green
        header().colorAt(0.98f) shouldBe Color.Red
    }

    @Test
    fun `should draw a blurred copy behind the image given Android 12 or later`() {
        showImage(composeTestRule.activity, Color.Red, rightColor = Color.Blue)

        setContent {
            GlassHeader(imageUrl = IMAGE_URL, modifier = headerOf400(), pageColor = Color.Black, image = {})
        }

        val besideTheEdge = header().colorAt(heightShare = 0.2f, fromCenter = -8)
        besideTheEdge.red shouldBeGreaterThan 0f
        besideTheEdge.blue shouldBeGreaterThan 0f
    }

    @Test
    fun `should fade the image slot down to where the blurred copy ends given no image`() {
        setContent {
            GlassHeader(
                imageUrl = null,
                modifier = headerOf400(),
                pageColor = Color.Red,
                image = { Box(Modifier.fillMaxSize().background(Color.Blue)) },
            )
        }

        assertImageOverPageColor(heightShare = 0.8f)
    }

    @Test
    @Config(sdk = [30])
    fun `should draw no blurred copy given Android 11`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent {
            GlassHeader(imageUrl = IMAGE_URL, modifier = headerOf400(), pageColor = Color.Red, image = {})
        }

        header().colorAt(0.2f) shouldBe Color.Red
    }

    @Test
    @Config(sdk = [30])
    fun `should fade the image down to where the blurred copy ends given Android 11`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent {
            GlassHeader(imageUrl = IMAGE_URL, modifier = headerOf400(), pageColor = Color.Red)
        }

        assertImageOverPageColor(heightShare = 0.8f)
        header().colorAt(0.98f) shouldBe Color.Red
    }

    @Test
    fun `should keep the height of the image area given taller content`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent {
            Box(Modifier.height(400.dp).verticalScroll(rememberScrollState())) {
                GlassHeader(
                    imageUrl = IMAGE_URL,
                    modifier = Modifier.testTag(HEADER_TAG).width(200.dp),
                    pageColor = Color.Red,
                    content = { Box(Modifier.height(380.dp)) },
                )
            }
        }

        header().assertHeightIsEqualTo(380.dp)
        header().colorAt(0.1f) shouldBe Color.Blue
        header().colorAt(0.8f) shouldBe Color.Red
    }

    @Test
    fun `should keep the height of the image area given a minimum height`() {
        showImage(composeTestRule.activity, Color.Blue)

        setContent {
            Box(Modifier.height(400.dp).verticalScroll(rememberScrollState())) {
                GlassHeader(
                    imageUrl = IMAGE_URL,
                    modifier = Modifier.testTag(HEADER_TAG).width(200.dp).heightIn(min = 390.dp),
                    pageColor = Color.Red,
                )
            }
        }

        header().assertHeightIsEqualTo(390.dp)
        header().colorAt(0.75f) shouldBe Color.Red
    }

    @Test
    @Config(sdk = [33], qualifiers = "w914dp-h411dp")
    fun `should take two thirds of the window height given a wide window`() {
        setContent { GlassHeader(imageUrl = null, modifier = Modifier.testTag(HEADER_TAG)) }

        header().assertHeightIsEqualTo(274.dp)
    }

    private fun assertImageOverPageColor(heightShare: Float) {
        val color = header().colorAt(heightShare)

        color.green shouldBe 0f
        color.blue shouldBeGreaterThan 0f
        color.red shouldBeGreaterThan 0f
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent { TvManiacTheme { content() } }
        composeTestRule.waitForIdle()
    }

    private fun headerOf400() = Modifier.testTag(HEADER_TAG).width(200.dp).height(400.dp)

    private fun header() = composeTestRule.onNodeWithTag(HEADER_TAG)

    private companion object {
        private const val HEADER_TAG = "header"
    }
}
