package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
public fun SegmentedProgressBar(
    segmentProgress: ImmutableList<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    segmentGap: Dp = TvManiacSpacing.xxSmall,
    trackColor: Color = MaterialTheme.colorScheme.secondary.copy(alpha = TvManiacOpacity.light),
) {
    if (segmentProgress.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(segmentGap),
    ) {
        segmentProgress.forEach { progress ->
            ProgressSegment(
                progress = progress,
                modifier = Modifier.weight(1f),
                height = height,
                trackColor = trackColor,
            )
        }
    }
}

@Composable
private fun ProgressSegment(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color,
) {
    val shape = RoundedCornerShape(height / 2)
    val progressColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                .height(height)
                .clip(shape)
                .background(progressColor),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SegmentedProgressBarPreview() {
    SegmentedProgressBar(
        segmentProgress = persistentListOf(1f, 0.5f, 0f),
        modifier = Modifier.fillMaxWidth(),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SegmentedProgressBarSinglePreview() {
    SegmentedProgressBar(
        segmentProgress = persistentListOf(0.75f),
        modifier = Modifier.fillMaxWidth(),
    )
}
