package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.core.graphics.ColorUtils
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider

private data class Glow(val x: Float, val y: Float, val radius: Float, val alpha: Float, val hueShift: Float)

private val glows = listOf(
    Glow(x = 0.55f, y = 0f, radius = 0.5f, alpha = 0.24f, hueShift = 0f),
    Glow(x = 0f, y = 0f, radius = 0.4f, alpha = 0.16f, hueShift = 12f),
    Glow(x = 1f, y = 0.2f, radius = 0.4f, alpha = 0.18f, hueShift = -22f),
)

internal fun Modifier.accentGlow(accent: Color): Modifier = drawWithCache {
    val brushes = glows.map { glow ->
        Brush.radialGradient(
            colors = listOf(accent.shiftHue(glow.hueShift).copy(alpha = glow.alpha), Color.Transparent),
            center = Offset(size.width * glow.x, size.height * glow.y),
            radius = size.height * glow.radius,
        )
    }
    onDrawBehind { brushes.forEach { brush -> drawRect(brush) } }
}

private fun Color.shiftHue(degrees: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    hsl[0] = (hsl[0] + degrees).mod(360f)
    return Color(ColorUtils.HSLToColor(hsl))
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun AccentGlowPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .accentGlow(MaterialTheme.colorScheme.secondary),
    )
}
