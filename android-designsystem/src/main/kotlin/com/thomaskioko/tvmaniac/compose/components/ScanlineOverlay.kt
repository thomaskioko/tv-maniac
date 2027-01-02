package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens

public data class ScanlineConfiguration(
    val enabled: Boolean,
    val color: Color,
    val lineHeight: Dp = 2.dp,
    val opacity: Float = 0.15f,
) {
    internal companion object {
        internal val Disabled: ScanlineConfiguration =
            ScanlineConfiguration(enabled = false, color = Color.Transparent)

        internal fun terminal(): ScanlineConfiguration = ScanlineConfiguration(
            enabled = true,
            color = Color(ColorTokens.SCANLINE_TERMINAL),
            opacity = 0.12f,
        )

        internal fun amber(): ScanlineConfiguration = ScanlineConfiguration(
            enabled = true,
            color = Color(ColorTokens.SCANLINE_AMBER),
            opacity = 0.12f,
        )

        internal fun snow(): ScanlineConfiguration = ScanlineConfiguration(
            enabled = true,
            color = Color(ColorTokens.SCANLINE_SNOW),
            opacity = 0.08f,
        )

        internal fun crimson(): ScanlineConfiguration = ScanlineConfiguration(
            enabled = true,
            color = Color(ColorTokens.SCANLINE_CRIMSON),
            opacity = 0.12f,
        )
    }
}

internal fun Theme.toScanlineConfiguration(): ScanlineConfiguration = when (this) {
    Theme.TERMINAL_THEME -> ScanlineConfiguration.terminal()
    Theme.AMBER_THEME -> ScanlineConfiguration.amber()
    Theme.SNOW_THEME -> ScanlineConfiguration.snow()
    Theme.CRIMSON_THEME -> ScanlineConfiguration.crimson()
    else -> ScanlineConfiguration.Disabled
}

@Composable
public fun ScanlineOverlay(
    configuration: ScanlineConfiguration,
    modifier: Modifier = Modifier,
) {
    if (!configuration.enabled) return

    val lineColor = configuration.color.copy(alpha = configuration.opacity)

    Canvas(modifier = modifier.fillMaxSize()) {
        val lineHeightPx = configuration.lineHeight.toPx()
        val lineSpacing = lineHeightPx * 2
        var y = 0f

        while (y < size.height) {
            drawRect(
                color = lineColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, lineHeightPx),
            )
            y += lineSpacing
        }
    }
}
