package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.DarkColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

internal const val CARD_ALPHA = 0.6f
internal const val ACCENT_TINT_ALPHA = 0.16f
private const val MUTED_TEXT_ALPHA = 0.68f
private const val FAINT_EDGE_ALPHA = 0.12f

internal val ColorScheme.isDarkTheme: Boolean
    get() = background == DarkColorScheme.background

internal val ColorScheme.mutedText: Color
    get() = if (isDarkTheme) onSurfaceVariant.copy(alpha = MUTED_TEXT_ALPHA) else onSurfaceVariant

internal val cardColor: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = CARD_ALPHA)

internal val faintBorder: BorderStroke
    @Composable get() = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = FAINT_EDGE_ALPHA))

@Composable
internal fun EpisodeIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(TvManiacTheme.colorScheme.accent.copy(alpha = ACCENT_TINT_ALPHA), MaterialTheme.shapes.medium)
            .padding(TvManiacSpacing.xSmall),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = TvManiacTheme.colorScheme.accent)
    }
}
