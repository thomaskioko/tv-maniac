package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing

@Composable
public fun CollapsibleSection(
    title: String,
    modifier: Modifier = Modifier,
    showMore: Boolean = false,
    moreContentDescription: String? = null,
    onMoreClick: () -> Unit = {},
    toggleTestTag: String? = null,
    moreTestTag: String? = null,
    contentSpacing: Dp = TvManiacSpacing.small,
    content: @Composable () -> Unit,
) {
    var collapsed by rememberSaveable(title) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().animateContentSize()) {
        SectionHeaderRow(
            title = title,
            showMore = showMore && !collapsed,
            moreContentDescription = moreContentDescription,
            collapsed = collapsed,
            onMoreClick = onMoreClick,
            onToggleCollapse = { collapsed = !collapsed },
            toggleTestTag = toggleTestTag,
            moreTestTag = moreTestTag,
        )

        if (!collapsed) {
            Spacer(modifier = Modifier.height(contentSpacing))
            content()
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    showMore: Boolean,
    moreContentDescription: String?,
    collapsed: Boolean,
    onMoreClick: () -> Unit,
    onToggleCollapse: () -> Unit,
    toggleTestTag: String?,
    moreTestTag: String?,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) -180f else 0f,
        animationSpec = tween(durationMillis = TvManiacMotion.mediumMillis),
        label = "collapseRotation",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.medium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(MaterialTheme.shapes.small)
                .then(if (moreTestTag != null) Modifier.testTag(moreTestTag) else Modifier)
                .clickable(enabled = showMore, onClick = onMoreClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false),
            )

            if (showMore) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = moreContentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(TvManiacIconSize.medium),
                )
            }
        }

        Box(
            modifier = Modifier
                .then(if (toggleTestTag != null) Modifier.testTag(toggleTestTag) else Modifier)
                .size(TvManiacIconSize.large)
                .clip(CircleShape)
                .clickable(onClick = onToggleCollapse)
                .border(
                    width = TvManiacBorder.regular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = TvManiacOpacity.half),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotation),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CollapsibleSectionPreview() {
    CollapsibleSection(
        title = "Your Lists",
        showMore = true,
        moreContentDescription = "More",
        onMoreClick = {},
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvManiacSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        ) {
            repeat(2) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
    }
}
