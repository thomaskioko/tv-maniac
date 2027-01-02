package com.thomaskioko.tvmaniac.compose.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.design.tokens.RadiusTokens

internal val tvManiacShapes = Shapes(
    small = RoundedCornerShape(RadiusTokens.SMALL.dp),
    medium = RoundedCornerShape(RadiusTokens.MEDIUM.dp),
    large = RoundedCornerShape(RadiusTokens.LARGE.dp),
    extraLarge = RoundedCornerShape(RadiusTokens.EXTRA_LARGE.dp),
)

private val fullShape = RoundedCornerShape(RadiusTokens.FULL.dp)

@Suppress("UnusedReceiverParameter")
public val Shapes.full: Shape
    get() = fullShape
