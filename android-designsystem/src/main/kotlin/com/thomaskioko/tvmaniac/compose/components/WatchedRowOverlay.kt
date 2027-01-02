package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
public fun WatchedRowOverlay(
    watchedLabel: String?,
    shape: Shape,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isReduceMotion = rememberReduceMotionEnabled()

    Box(modifier = modifier) {
        Box(modifier = if (watchedLabel == null) Modifier else Modifier.clearAndSetSemantics {}) {
            content()
        }

        Crossfade(
            targetState = watchedLabel,
            modifier = Modifier.matchParentSize(),
            animationSpec = if (isReduceMotion) snap() else tween(TvManiacMotion.slowMillis),
            label = "WatchedRow",
        ) { label ->
            if (label != null) {
                WatchedRow(
                    label = label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                            testTagsAsResourceId = true
                        }
                        .testTag(testTag),
                )
            }
        }
    }
}

@Composable
private fun WatchedRow(
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(TvManiacTheme.colorScheme.success)
            .pointerInput(Unit) {}
            .padding(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(TvManiacIconSize.medium),
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = TvManiacTheme.colorScheme.scrim,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = TvManiacTheme.colorScheme.scrim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchedRowOverlayPreview() {
    WatchedRowOverlay(
        watchedLabel = "Watched S06E01 · Circle of Life",
        shape = MaterialTheme.shapes.medium,
        testTag = "",
    ) {
        Box(
            modifier = Modifier
                .width(360.dp)
                .height(120.dp),
        )
    }
}
