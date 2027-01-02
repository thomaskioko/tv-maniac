package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

internal val SELECTED_OUTLINE_WIDTH = TvManiacBorder.regular

@Composable
public fun TvManiacChip(
    text: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selected: Boolean = true,
    enabled: Boolean = true,
) {
    val pill = TvManiacTheme.colorScheme.pill
    val onPill = TvManiacTheme.colorScheme.onPill
    val accent = MaterialTheme.colorScheme.secondary
    val contentColor = onPill ?: accent
    val containerColor = pill ?: accent.copy(alpha = TvManiacOpacity.faint)
    val border = onPill?.takeIf { selected }?.let { BorderStroke(SELECTED_OUTLINE_WIDTH, it) }
    val label: @Composable () -> Unit = {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            modifier = Modifier.padding(vertical = TvManiacSpacing.xSmall),
        )
    }

    if (onClick == null) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = FilterChipDefaults.Height)
                .background(color = containerColor, shape = MaterialTheme.shapes.small)
                .padding(horizontal = TvManiacSpacing.medium),
            contentAlignment = Alignment.Center,
        ) {
            label()
        }
    } else {
        FilterChip(
            modifier = modifier,
            selected = selected,
            onClick = onClick,
            label = label,
            enabled = enabled,
            leadingIcon = null,
            border = border,
            shape = MaterialTheme.shapes.small,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = containerColor,
                labelColor = contentColor,
                selectedContainerColor = pill ?: accent.copy(alpha = 0.24f),
                selectedLabelColor = contentColor,
            ),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ChipItemSelectedPreview() {
    TvManiacChip(
        selected = true,
        text = "Season 1",
        onClick = {},
    )
}
