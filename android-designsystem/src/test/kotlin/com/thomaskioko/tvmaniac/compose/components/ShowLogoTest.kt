package com.thomaskioko.tvmaniac.compose.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.decode.DataSource
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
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
internal class ShowLogoTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should keep the height of the logo area given the logo loads`() {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Green, loaded = loaded)

        setLogo(IMAGE_URL)
        logoArea().assertHeightIsEqualTo(70.dp)
        showsTitle() shouldBe true

        loaded.complete(Unit)
        composeTestRule.waitForIdle()

        showsTitle() shouldBe false
        isLogoColor() shouldBe true
        logoArea().assertHeightIsEqualTo(70.dp)
    }

    @Test
    fun `should show the logo in place of the title given its address arrives later`() {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Green, loaded = loaded)
        var logoUrl by mutableStateOf<String?>(null)
        setContent { ShowLogo(title = TITLE, logoUrl = logoUrl, modifier = Modifier.testTag(LOGO_TAG), color = TITLE_COLOR) }

        logoUrl = IMAGE_URL
        composeTestRule.waitForIdle()
        showsTitle() shouldBe true

        loaded.complete(Unit)
        composeTestRule.waitForIdle()

        showsTitle() shouldBe false
        isLogoColor() shouldBe true
    }

    @Test
    fun `should be one heading with the title as its label given a logo`() {
        showImage(composeTestRule.activity, Color.Green)

        setLogo(IMAGE_URL)

        isLogoColor() shouldBe true
        assertOneHeadingWithTheTitleOnce()
    }

    @Test
    fun `should be one heading with the title as its label given no logo`() {
        setLogo(logoUrl = null)

        showsTitle() shouldBe true
        assertOneHeadingWithTheTitleOnce()
    }

    @Test
    fun `should keep its space without a heading given an empty title`() {
        setContent { ShowLogo(title = "", logoUrl = null, modifier = Modifier.testTag(LOGO_TAG)) }

        composeTestRule.onAllNodes(isHeading()).assertCountEquals(0)
        logoArea().assertHeightIsEqualTo(70.dp)
    }

    @Test
    fun `should show the title given the logo fails to load`() {
        showImage(composeTestRule.activity, Color.Green, fails = true)

        setLogo(IMAGE_URL)

        showsTitle() shouldBe true
    }

    @Test
    fun `should fade the logo in given it comes from the network`() {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Green, loaded = loaded)
        setLogo(IMAGE_URL)

        finishLoadingHalfOfTheFadeAgo(loaded)

        val halfWay = logoArea().colorAt(0.7f)
        halfWay.green shouldBeGreaterThan 0.05f
        halfWay.green shouldBeLessThan 0.95f
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 2)
        isLogoColor() shouldBe true
    }

    @Test
    fun `should show the logo at once given reduced motion`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

        assertShownAtOnce(DataSource.NETWORK)
    }

    @Test
    fun `should show the logo at once given it is in the memory cache`() {
        assertShownAtOnce(DataSource.MEMORY_CACHE)
    }

    @Test
    fun `should keep the white title readable given a pale background`() {
        composeTestRule.setContent {
            TvManiacTheme(appTheme = Theme.LIGHT_THEME) {
                Box(Modifier.width(280.dp).background(PALE)) {
                    ShowLogo(title = TITLE, logoUrl = null, modifier = Modifier.testTag(LOGO_TAG))
                }
            }
        }

        contrastAroundTheTitle() shouldBeGreaterThan LARGE_TEXT_CONTRAST
    }

    private fun contrastAroundTheTitle(): Float {
        val bitmap = logoArea().captureToImage().asAndroidBitmap()
        val columns = 0 until bitmap.width
        val rows = 0 until bitmap.height
        fun isTitle(x: Int, y: Int) = x in columns && y in rows && bitmap.getPixel(x, y) == Color.White.toArgb()
        fun isNearTitle(x: Int, y: Int, distance: Int) =
            (-distance..distance).any { dx -> (-distance..distance).any { dy -> isTitle(x + dx, y + dy) } }

        val around = columns.flatMap { x ->
            rows.filter { y -> isNearTitle(x, y, EDGE + 1) && !isNearTitle(x, y, EDGE) }
                .map { y -> Color(bitmap.getPixel(x, y)).luminance() }
        }.sorted()

        return 1.05f / (around[around.size / 2] + 0.05f)
    }

    private fun assertShownAtOnce(dataSource: DataSource) {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Green, dataSource = dataSource, loaded = loaded)
        setLogo(IMAGE_URL)

        finishLoadingHalfOfTheFadeAgo(loaded)

        isLogoColor() shouldBe true
    }

    private fun assertOneHeadingWithTheTitleOnce() {
        composeTestRule.onAllNodes(isHeading()).assertCountEquals(1)
        logoArea().assert(isHeading()).assertContentDescriptionEquals(TITLE)
        composeTestRule.onAllNodes(hasText(TITLE) or hasContentDescription(TITLE), useUnmergedTree = true).assertCountEquals(1)
    }

    private fun finishLoadingHalfOfTheFadeAgo(loaded: CompletableDeferred<Unit>) {
        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE)
        showsTitle() shouldBe false
    }

    private fun showsTitle(): Boolean = logoArea().hasPixelOf(TITLE_COLOR)

    private fun isLogoColor(): Boolean {
        val color = logoArea().colorAt(0.7f)
        return color.green > 0.95f && color.red < 0.05f && color.blue < 0.05f
    }

    private fun setLogo(logoUrl: String?) {
        setContent { ShowLogo(title = TITLE, logoUrl = logoUrl, modifier = Modifier.testTag(LOGO_TAG), color = TITLE_COLOR) }
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            TvManiacTheme {
                Box(Modifier.width(280.dp).background(Color.Black)) { content() }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun logoArea() = composeTestRule.onNodeWithTag(LOGO_TAG)

    private companion object {
        private const val TITLE = "Gravity Falls"
        private const val LOGO_TAG = "logo"
        private const val HALF_OF_THE_FADE = 150L
        private val TITLE_COLOR = Color.Magenta
        private val PALE = Color(0xFFBFC1C2)
        private const val LARGE_TEXT_CONTRAST = 3f
        private const val EDGE = 1
    }
}
