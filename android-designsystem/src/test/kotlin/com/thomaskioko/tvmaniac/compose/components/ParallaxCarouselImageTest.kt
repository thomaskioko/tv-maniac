package com.thomaskioko.tvmaniac.compose.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import coil.Coil
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.floats.shouldBeGreaterThan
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
@Config(sdk = [33], qualifiers = "w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class ParallaxCarouselImageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var pageColor = Color.Unspecified

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should fade the image into the page color given an image`() {
        showImage(composeTestRule.activity, Color.Blue)

        setPage(imageUrl = IMAGE_URL)

        page().colorAt(0.2f) shouldBe Color.Blue
        page().colorAt(0.98f) shouldBe pageColor
    }

    @Test
    fun `should fade the placeholder into the page color given no image`() {
        setPage(imageUrl = null)

        page().colorAt(0.98f) shouldBe pageColor
    }

    @Test
    fun `should show the blurred copy beside the image given a swipe moved it aside`() {
        showImage(composeTestRule.activity, Color.Blue)

        setPage(imageUrl = IMAGE_URL, pageOffset = 0.5f)

        val beside = page().colorAt(heightShare = 0.2f, fromCenter = -340)
        beside.blue shouldBeGreaterThan beside.green
        page().colorAt(heightShare = 0.2f, fromCenter = 300) shouldBe Color.Blue
    }

    @Test
    @Config(sdk = [30], qualifiers = "w411dp-h914dp-mdpi")
    fun `should show a placeholder behind the moving image given a swipe on Android 11`() {
        showImage(composeTestRule.activity, Color.Blue)

        setPage(imageUrl = IMAGE_URL, pageOffset = 0.5f)

        page().colorAt(0.2f) shouldNotBe pageColor
        page().colorAt(0.98f) shouldBe pageColor
    }

    @Test
    fun `should not compose the pages again given the pager moves`() {
        setContent {
            val state = rememberPagerState(pageCount = { 3 })
            HorizontalPager(state = state, modifier = Modifier.testTag(PAGE_TAG).width(WIDTH).height(HEIGHT)) { page ->
                ParallaxCarouselImage(state = state, currentPage = page, imageUrl = null)
            }
        }
        composeTestRule.mainClock.autoAdvance = false
        page().performTouchInput {
            down(center)
            moveBy(Offset(-viewConfiguration.touchSlop * 2, 0f))
        }
        composeTestRule.mainClock.advanceTimeBy(FRAMES)
        val changes = changeCount()

        page().performTouchInput { moveBy(Offset(-100f, 0f)) }
        composeTestRule.mainClock.advanceTimeBy(FRAMES)

        changeCount() shouldBe changes
    }

    private fun changeCount(): Long = Recomposer.runningRecomposers.value.sumOf { it.changeCount }

    private fun setPage(imageUrl: String?, pageOffset: Float = 0f) {
        setContent {
            val state = PagerState(currentPage = 0, currentPageOffsetFraction = pageOffset) { 2 }
            Box(Modifier.testTag(PAGE_TAG).width(WIDTH).height(HEIGHT)) {
                ParallaxCarouselImage(state = state, currentPage = 0, imageUrl = imageUrl)
            }
        }
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            TvManiacTheme {
                pageColor = MaterialTheme.colorScheme.background
                content()
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun page() = composeTestRule.onNodeWithTag(PAGE_TAG)

    private companion object {
        private const val PAGE_TAG = "page"
        private const val FRAMES = 500L
        private val WIDTH = 411.dp
        private val HEIGHT = 600.dp
    }
}
