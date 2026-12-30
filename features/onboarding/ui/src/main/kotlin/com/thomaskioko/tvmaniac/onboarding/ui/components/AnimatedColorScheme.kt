package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

private const val THEME_CHANGE_MILLIS = 200

@Composable
internal fun animatedColorScheme(reduceMotion: Boolean): ColorScheme {
    val colorScheme = MaterialTheme.colorScheme
    val background by animatedColor(colorScheme.background, reduceMotion)
    val surface by animatedColor(colorScheme.surface, reduceMotion)
    val primary by animatedColor(colorScheme.primary, reduceMotion)
    val secondary by animatedColor(colorScheme.secondary, reduceMotion)
    val onSecondary by animatedColor(colorScheme.onSecondary, reduceMotion)
    val onSurface by animatedColor(colorScheme.onSurface, reduceMotion)
    val onSurfaceVariant by animatedColor(colorScheme.onSurfaceVariant, reduceMotion)

    return colorScheme.copy(
        background = background,
        surface = surface,
        primary = primary,
        secondary = secondary,
        onSecondary = onSecondary,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
    )
}

@Composable
private fun animatedColor(color: Color, reduceMotion: Boolean) = animateColorAsState(
    targetValue = color,
    animationSpec = if (reduceMotion) snap() else tween(THEME_CHANGE_MILLIS),
    label = "ThemeColor",
)
