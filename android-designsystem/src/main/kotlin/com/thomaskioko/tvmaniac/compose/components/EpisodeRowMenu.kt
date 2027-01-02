package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.compose.util.rememberHapticFeedback
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_action_more
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.testtags.episodetracking.EpisodeActionsTestTags
import kotlinx.collections.immutable.ImmutableList

public data class EpisodeRowMenuItem(
    val key: String,
    val label: String,
    val isDestructive: Boolean,
    val startsGroup: Boolean,
    val onClick: () -> Unit,
)

@Composable
public fun EpisodeRowMenu(
    episodeId: Long?,
    items: ImmutableList<EpisodeRowMenuItem>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    menuAnchor: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable (gestures: Modifier, openMenu: (() -> Unit)?) -> Unit,
) {
    var isExpanded by remember(episodeId, items.isEmpty()) { mutableStateOf(false) }
    var menuItems by remember(episodeId) { mutableStateOf(items) }
    if (items.isNotEmpty()) menuItems = items
    val openMenu: (() -> Unit)? = onLongClick ?: if (items.isEmpty()) null else ({ isExpanded = true })
    val targetScale = if (isExpanded) OPEN_ROW_SCALE else 1f
    val animatedScale = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(TvManiacMotion.mediumMillis),
        label = "EpisodeRowScale",
    )
    val isReduceMotion = rememberReduceMotionEnabled()

    Box(
        modifier = modifier.graphicsLayer {
            val scale = if (isReduceMotion) targetScale else animatedScale.value
            scaleX = scale
            scaleY = scale
        },
    ) {
        content(Modifier.rowGestures(onClick, openMenu), openMenu)

        key(episodeId) {
            Box(modifier = Modifier.matchParentSize().then(menuAnchor)) {
                DropdownMenu(
                    expanded = isExpanded,
                    onDismissRequest = { isExpanded = false },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag(EpisodeActionsTestTags.MENU),
                ) {
                    menuItems.forEach { item ->
                        if (item.startsGroup) HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = item.label,
                                    color = if (item.isDestructive) MaterialTheme.colorScheme.error else Color.Unspecified,
                                )
                            },
                            onClick = {
                                isExpanded = false
                                item.onClick()
                            },
                            modifier = Modifier.testTag(EpisodeActionsTestTags.menuItem(item.key)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.rowGestures(onClick: (() -> Unit)?, openMenu: (() -> Unit)?): Modifier {
    val label = MR.strings.label_action_more.resolve(LocalContext.current)
    val currentOpenMenu by rememberUpdatedState(openMenu)
    val pulse by rememberUpdatedState(rememberHapticFeedback())
    return when {
        onClick != null -> combinedClickable(
            onClick = onClick,
            onLongClickLabel = openMenu?.let { label },
            onLongClick = openMenu,
            hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
        )
        openMenu != null ->
            pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        pulse()
                        currentOpenMenu?.invoke()
                    },
                )
            }
                .semantics(mergeDescendants = true) {
                    onLongClick(label) {
                        openMenu()
                        true
                    }
                }
        else -> this
    }
}

private const val OPEN_ROW_SCALE = 1.02f
