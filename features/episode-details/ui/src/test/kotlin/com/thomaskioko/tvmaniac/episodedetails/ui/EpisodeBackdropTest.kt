package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.thomaskioko.tvmaniac.compose.theme.DarkColorScheme
import com.thomaskioko.tvmaniac.compose.theme.LightColorScheme
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import org.junit.Test

private const val SMALLEST_TEXT_CONTRAST = 4.5f

class EpisodeBackdropTest {

    @Test
    fun `should keep the text readable over a white and a black image in the light and dark themes`() {
        listOf(LightColorScheme, DarkColorScheme).forEach { colors ->
            listOf(Color.White, Color.Black).forEach { image ->
                val page = colors.backdropCover.compositeOver(image)
                val card = colors.surfaceVariant.copy(alpha = CARD_ALPHA).compositeOver(page)

                listOf(colors.onSurface, colors.onSurfaceVariant, colors.mutedText).forEach { text ->
                    contrast(text.compositeOver(page), page) shouldBeGreaterThanOrEqual SMALLEST_TEXT_CONTRAST
                    contrast(text.compositeOver(card), card) shouldBeGreaterThanOrEqual SMALLEST_TEXT_CONTRAST
                }
                contrast(colors.secondary, page) shouldBeGreaterThanOrEqual SMALLEST_TEXT_CONTRAST
                contrast(colors.secondary, card) shouldBeGreaterThanOrEqual SMALLEST_TEXT_CONTRAST
            }
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())

        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
