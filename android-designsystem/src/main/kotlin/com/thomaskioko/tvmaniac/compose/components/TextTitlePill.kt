package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_action_more
import com.thomaskioko.tvmaniac.i18n.resolve

@Composable
public fun TextTitlePill(
    showName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    onLongClick: (() -> Unit)? = null,
) {
    val longClickLabel = MR.strings.label_action_more.resolve(LocalContext.current)

    Surface(
        modifier = modifier.combinedClickable(
            onClick = onClick,
            onLongClickLabel = onLongClick?.let { longClickLabel },
            onLongClick = onLongClick,
            hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
        ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(TvManiacBorder.regular, MaterialTheme.colorScheme.onSurface),
    ) {
        Row(
            modifier = Modifier.padding(
                start = TvManiacSpacing.xSmall,
                end = TvManiacSpacing.xxSmall,
                top = TvManiacSpacing.xxSmall,
                bottom = TvManiacSpacing.xxSmall,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = showName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                modifier = Modifier.size(TvManiacIconSize.small),
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TextTitlePillPreview() {
    TextTitlePill(
        showName = "The Walking Dead: Daryl Dixon",
        onClick = {},
    )
}
