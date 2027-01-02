package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.thomaskioko.tvmaniac.design.tokens.GradientStop
import com.thomaskioko.tvmaniac.design.tokens.GradientTokens

public object TvManiacGradient {
    public fun image(color: Color): Brush = GradientTokens.image.toVerticalBrush(color)

    public fun collage(color: Color): Brush = GradientTokens.collage.toVerticalBrush(color)

    public fun posterWall(color: Color): Brush = GradientTokens.posterWall.toVerticalBrush(color)
}

private fun List<GradientStop>.toVerticalBrush(color: Color): Brush =
    Brush.verticalGradient(*map { it.position to color.copy(alpha = it.opacity) }.toTypedArray())
