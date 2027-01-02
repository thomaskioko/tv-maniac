package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_episode_action_mark_unwatched
import com.thomaskioko.tvmaniac.i18n.label_episode_action_mark_watched
import com.thomaskioko.tvmaniac.i18n.resolve

@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun MarkWatchedButton(
    isWatched: Boolean,
    isUpdating: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    hapticEnabled: Boolean = LocalHapticFeedbackEnabled.current,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .size(TvManiacControlSize.small)
            .combinedClickable(
                enabled = !isUpdating,
                onClick = {
                    if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
                onLongClick = onLongPress,
                hapticFeedbackEnabled = hapticEnabled,
            ),
        shape = CircleShape,
        color = if (isWatched) TvManiacTheme.colorScheme.success else TvManiacTheme.colorScheme.grey,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isUpdating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(TvManiacIconSize.small),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    modifier = Modifier.size(TvManiacIconSize.small),
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
internal fun markWatchedLabel(isWatched: Boolean): String = if (isWatched) {
    MR.strings.label_episode_action_mark_unwatched.resolve(LocalContext.current)
} else {
    MR.strings.label_episode_action_mark_watched.resolve(LocalContext.current)
}
