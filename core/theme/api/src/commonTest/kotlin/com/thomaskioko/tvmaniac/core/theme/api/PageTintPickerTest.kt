package com.thomaskioko.tvmaniac.core.theme.api

import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.test.Test

class PageTintPickerTest {

    @Test
    fun `should pick no tint given no pixels`() {
        PageTintPicker.pick(intArrayOf(), isDark = true) shouldBe null
        PageTintPicker.pick(intArrayOf(), isDark = false) shouldBe null
    }

    @Test
    fun `should pick a dark tint of the color given one color and a dark theme`() {
        PageTintPicker.pick(pixelsOf(RED to 4), isDark = true) shouldBe tint(0x280B0B, 0x351A1A, 0x3E2323, pill = 0x671E1E, onPill = WHITE)
    }

    @Test
    fun `should pick a pale tint of the color given one color and a light theme`() {
        PageTintPicker.pick(pixelsOf(RED to 4), isDark = false) shouldBe tint(0xF5D6D6, 0xFAEBEB, 0xE6C9C9, pill = 0xE79D9D, onPill = BLACK)
    }

    @Test
    fun `should pick the color with more pixels given two colors`() {
        PageTintPicker.pick(pixelsOf(RED to 6, BLUE to 4), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(RED to 1), isDark = true)
        PageTintPicker.pick(pixelsOf(RED to 4, BLUE to 6), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(BLUE to 1), isDark = true)
    }

    @Test
    fun `should pick the vivid color given a dull color with more pixels`() {
        PageTintPicker.pick(pixelsOf(DULL_RED to 30, BLUE to 10), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(BLUE to 1), isDark = true)
    }

    @Test
    fun `should average the hue and saturation of the strongest hue group given several colors`() {
        PageTintPicker.pick(pixelsOf(RED to 3, DIM_ORANGE_RED to 3), isDark = true) shouldBe
            tint(0x280D0B, 0x351C1A, 0x3E2523, pill = 0x67211E, onPill = WHITE)
        PageTintPicker.pick(pixelsOf(SOFT_RED to 1, FAINT_RED to 1), isDark = true)?.background shouldBe opaque(0x211212)
        PageTintPicker.pick(pixelsOf(RED to 6, ORANGE to 2), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(RED to 1), isDark = true)
    }

    @Test
    fun `should pick a gray tint given gray pixels`() {
        PageTintPicker.pick(pixelsOf(GRAY to 4), isDark = true) shouldBe tint(0x1A1A1A, 0x282828, 0x313131, pill = 0x424242, onPill = WHITE)
        PageTintPicker.pick(pixelsOf(GRAY to 4), isDark = false) shouldBe
            tint(0xE6E6E6, 0xF3F3F3, 0xD8D8D8, pill = 0xC2C2C2, onPill = BLACK)
    }

    @Test
    fun `should pick a gray tint given black and white pixels`() {
        PageTintPicker.pick(pixelsOf(BLACK to 4), isDark = true) shouldBe PageTintPicker.pick(pixelsOf(GRAY to 1), isDark = true)
        PageTintPicker.pick(pixelsOf(BLACK to 2, WHITE to 2), isDark = false) shouldBe
            PageTintPicker.pick(pixelsOf(GRAY to 1), isDark = false)
    }

    @Test
    fun `should give gray black and white pixels no weight given one colored pixel`() {
        PageTintPicker.pick(pixelsOf(GRAY to 20, BLACK to 20, WHITE to 20, BLUE to 1), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(BLUE to 1), isDark = true)
    }

    @Test
    fun `should pick a gray tint given almost black and almost gray pixels`() {
        PageTintPicker.pick(pixelsOf(ALMOST_BLACK to 4), isDark = true) shouldBe PageTintPicker.pick(pixelsOf(GRAY to 1), isDark = true)
        PageTintPicker.pick(pixelsOf(ALMOST_GRAY to 4), isDark = false) shouldBe PageTintPicker.pick(pixelsOf(GRAY to 1), isDark = false)
        PageTintPicker.pick(pixelsOf(ALMOST_GRAY to 20, BLUE to 1), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(BLUE to 1), isDark = true)
    }

    @Test
    fun `should give a pixel a weight given a channel difference of 8`() {
        PageTintPicker.pick(pixelsOf(FAINTEST_RED to 4), isDark = true) shouldNotBe PageTintPicker.pick(pixelsOf(GRAY to 1), isDark = true)
    }

    @Test
    fun `should count half of the neighbor groups given two close hues against one stronger color`() {
        PageTintPicker.pick(pixelsOf(GREEN to 5, RED to 4, ORANGE to 3), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(RED to 1), isDark = true)
        PageTintPicker.pick(pixelsOf(GREEN to 5, RED to 3, ORANGE to 3), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(GREEN to 1), isDark = true)
    }

    @Test
    fun `should treat hues on both sides of zero degrees as neighbors given red and crimson pixels`() {
        PageTintPicker.pick(pixelsOf(GREEN to 5, RED to 4, CRIMSON to 3), isDark = true) shouldBe
            tint(0x280B0B, 0x351A1A, 0x3E2323, pill = 0x671E1E, onPill = WHITE)
        PageTintPicker.pick(pixelsOf(GREEN to 5, RED to 3, CRIMSON to 4), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(CRIMSON to 1), isDark = true)
    }

    @Test
    fun `should pick one of the two colors given an empty hue group between them`() {
        PageTintPicker.pick(pixelsOf(CRIMSON to 4, ORANGE to 4), isDark = true) shouldBe
            PageTintPicker.pick(pixelsOf(ORANGE to 1), isDark = true)
    }

    @Test
    fun `should give no weight given fully transparent pixels`() {
        val pixels = IntArray(20) { BLUE } + pixelsOf(RED to 1)

        PageTintPicker.pick(pixels, isDark = true) shouldBe PageTintPicker.pick(pixelsOf(RED to 1), isDark = true)
    }

    @Test
    fun `should keep white text readable on the dark tint given each hue`() {
        lowestContrast(WHITE, isDark = true) { it.background } shouldBeGreaterThanOrEqual 7.0
        lowestContrast(WHITE, isDark = true) { it.surface } shouldBeGreaterThanOrEqual 7.0
        lowestContrast(WHITE, isDark = true) { it.surfaceVariant } shouldBeGreaterThanOrEqual 7.0
    }

    @Test
    fun `should keep dark text readable on the light tint given each hue`() {
        lowestContrast(DARK_TEXT, isDark = false) { it.background } shouldBeGreaterThanOrEqual 7.0
        lowestContrast(DARK_TEXT, isDark = false) { it.surface } shouldBeGreaterThanOrEqual 7.0
        lowestContrast(DARK_TEXT, isDark = false) { it.surfaceVariant } shouldBeGreaterThanOrEqual 7.0
    }

    @Test
    fun `should keep the text on a pill readable given each hue at its lowest and highest saturation`() {
        lowestPillContrast(isDark = true) { it.onPill } shouldBeGreaterThanOrEqual 4.5
        lowestPillContrast(isDark = false) { it.onPill } shouldBeGreaterThanOrEqual 4.5
    }

    @Test
    fun `should keep a pill apart from the page and the cards given each hue at its lowest and highest saturation`() {
        lowestPillContrast(isDark = true) { it.background } shouldBeGreaterThanOrEqual 1.15
        lowestPillContrast(isDark = true) { it.surface } shouldBeGreaterThanOrEqual 1.15
        lowestPillContrast(isDark = false) { it.background } shouldBeGreaterThanOrEqual 1.15
        lowestPillContrast(isDark = false) { it.surface } shouldBeGreaterThanOrEqual 1.15
    }

    private fun lowestPillContrast(isDark: Boolean, against: (PageTint) -> Int): Double {
        val mostSaturated = (0..359).map { colorOfHue(it) }
        val leastSaturated = (0..359).map { colorOfHue(it, chroma = 8) } + opaque(GRAY)
        return (mostSaturated + leastSaturated).minOf { pixel ->
            val tint = PageTintPicker.pick(intArrayOf(pixel), isDark = isDark).shouldNotBeNull()
            contrast(tint.pill, against(tint))
        }
    }

    private fun lowestContrast(text: Int, isDark: Boolean, color: (PageTint) -> Int): Double = (0..359).minOf { hue ->
        val tint = PageTintPicker.pick(intArrayOf(colorOfHue(hue)), isDark = isDark).shouldNotBeNull()
        contrast(opaque(text), color(tint))
    }

    private fun colorOfHue(hue: Int, chroma: Int = 255): Int {
        fun channel(offset: Int): Int {
            val position = (offset + hue / 60.0) % 6
            return 255 - chroma + ((1 - position.coerceAtMost(4 - position).coerceIn(0.0, 1.0)) * chroma).roundToInt()
        }
        return opaque((channel(5) shl 16) or (channel(3) shl 8) or channel(1))
    }

    private fun contrast(first: Int, second: Int): Double =
        (maxOf(luminance(first), luminance(second)) + 0.05) / (minOf(luminance(first), luminance(second)) + 0.05)

    private fun luminance(color: Int): Double {
        fun linear(shift: Int): Double {
            val value = (color shr shift and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }

    private fun pixelsOf(vararg colors: Pair<Int, Int>): IntArray =
        colors.flatMap { (color, count) -> List(count) { opaque(color) } }.toIntArray()

    private fun tint(background: Int, surface: Int, surfaceVariant: Int, pill: Int, onPill: Int): PageTint = PageTint(
        background = opaque(background),
        surface = opaque(surface),
        surfaceVariant = opaque(surfaceVariant),
        pill = opaque(pill),
        onPill = opaque(onPill),
    )

    private fun opaque(color: Int): Int = color or (0xFF shl 24)

    private companion object {
        const val BLACK = 0x000000
        const val GRAY = 0x808080
        const val WHITE = 0xFFFFFF
        const val RED = 0xFF0000
        const val BLUE = 0x0000FF
        const val ORANGE = 0xFF5500
        const val CRIMSON = 0xFF0033
        const val GREEN = 0x00FF00
        const val DARK_TEXT = 0x1F2123
        const val DULL_RED = 0x645050
        const val DIM_ORANGE_RED = 0x551100
        const val SOFT_RED = 0x785050
        const val FAINT_RED = 0x645A5A
        const val ALMOST_BLACK = 0x010000
        const val ALMOST_GRAY = 0x878080
        const val FAINTEST_RED = 0x888080
    }
}
