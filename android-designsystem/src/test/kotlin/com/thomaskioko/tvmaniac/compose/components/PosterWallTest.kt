package com.thomaskioko.tvmaniac.compose.components

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w900dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class PosterWallTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var posterCount by mutableStateOf(20)
    private var wallId by mutableStateOf(0)

    @Test
    fun `should drift at one speed given the list grows`() {
        composeTestRule.mainClock.autoAdvance = false
        showWall()
        val start = wall()
        composeTestRule.mainClock.advanceTimeBy(1_000)
        posterCount = 40
        composeTestRule.mainClock.advanceTimeBy(4_000)
        val grown = wall()

        wallId = 1
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeBy(5_000)

        grown.sameAs(start) shouldBe false
        difference(grown, wall()) shouldBe 0
    }

    @Test
    fun `should cover the top corners at each moment given a wide wall`() {
        composeTestRule.mainClock.autoAdvance = false
        posterCount = 4
        showWall(DpSize(852.dp, 165.dp))

        repeat(28) {
            val wall = wall()
            isCovered(wall, fromX = 0) shouldBe true
            isCovered(wall, fromX = wall.width - CORNER) shouldBe true
            composeTestRule.mainClock.advanceTimeBy(1_000)
        }
    }

    private fun showWall(size: DpSize = DpSize(411.dp, 384.dp)) {
        composeTestRule.setContent {
            TvManiacTheme {
                key(wallId) {
                    Box(modifier = Modifier.testTag(WALL_TAG).background(Color.White).padding(bottom = 10.dp)) {
                        PosterWall(
                            posterUrls = List(posterCount) { "poster $it" }.toImmutableList(),
                            modifier = Modifier.requiredSize(size),
                        )
                    }
                }
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    private fun wall(): Bitmap = composeTestRule.onNodeWithTag(WALL_TAG).captureToImage().asAndroidBitmap()

    private fun difference(first: Bitmap, second: Bitmap): Int =
        pixels(first).zip(pixels(second)).count { (a, b) -> abs((a and 0xFF) - (b and 0xFF)) > TOLERANCE }

    private fun isCovered(wall: Bitmap, fromX: Int): Boolean {
        val background = wall.getPixel(wall.width / 2, wall.height - 1)
        return (fromX until fromX + CORNER).any { x -> (0 until CORNER).any { y -> wall.getPixel(x, y) != background } }
    }

    private fun pixels(bitmap: Bitmap): List<Int> = IntArray(bitmap.width * bitmap.height)
        .also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
        .toList()

    private companion object {
        const val WALL_TAG = "poster_wall"
        const val CORNER = 24
        const val TOLERANCE = 6
    }
}
