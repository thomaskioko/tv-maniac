package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsLabels
import com.thomaskioko.tvmaniac.episodedetails.presenter.WatchModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun WatchHistorySection(
    watchHistory: ImmutableList<WatchModel>,
    canWatchAgain: Boolean,
    isActive: Boolean,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (watchHistory.isEmpty() && !canWatchAgain) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.medium),
        shape = MaterialTheme.shapes.medium,
        color = cardColor,
    ) {
        Column(
            modifier = Modifier.padding(TvManiacSpacing.small),
            verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            ) {
                EpisodeIconTile(icon = Icons.Outlined.Schedule)
                EpisodeSectionTitle(title = labels.watchHistory)
            }

            watchHistory.forEach { watch ->
                key(watch.id) {
                    WatchRow(watch = watch, isActive = isActive, labels = labels, onAction = onAction)
                }
            }

            if (canWatchAgain) {
                WatchAgainRow(label = labels.watchAgain, onClick = { onAction(EpisodeDetailsAction.WatchAgainClicked) })
            }
        }
    }
}

@Composable
private fun WatchRow(
    watch: WatchModel,
    isActive: Boolean,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    var isMenuOpen by remember(isActive) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(faintBorder, MaterialTheme.shapes.medium)
            .heightIn(min = TvManiacSpacing.xxLarge)
            .padding(start = TvManiacSpacing.small, end = TvManiacSpacing.xxSmall, top = TvManiacSpacing.xSmall, bottom = TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = watch.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = watch.date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box {
            IconButton(
                onClick = { isMenuOpen = true },
                enabled = isActive,
                modifier = Modifier.testTag(EpisodeDetailsTestTags.watchMenuButton(watch.id)),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreHoriz,
                    contentDescription = labels.more,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }

            DropdownMenu(
                expanded = isMenuOpen,
                onDismissRequest = { isMenuOpen = false },
                modifier = Modifier.semantics { testTagsAsResourceId = true },
            ) {
                if (watch.canChangeDate) {
                    DropdownMenuItem(
                        text = { Text(text = labels.changeDate) },
                        onClick = {
                            isMenuOpen = false
                            onAction(EpisodeDetailsAction.ChangeDateClicked)
                        },
                        modifier = Modifier.testTag(EpisodeDetailsTestTags.CHANGE_DATE_MENU_ITEM_TEST_TAG),
                    )
                }

                DropdownMenuItem(
                    text = { Text(text = labels.removeFromHistory, color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        isMenuOpen = false
                        onAction(EpisodeDetailsAction.RemoveWatchClicked)
                    },
                    modifier = Modifier.testTag(EpisodeDetailsTestTags.REMOVE_WATCH_MENU_ITEM_TEST_TAG),
                )
            }
        }
    }
}

@Composable
private fun WatchAgainRow(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(EpisodeDetailsTestTags.WATCH_AGAIN_BUTTON_TEST_TAG)
            .heightIn(min = TvManiacSpacing.xxLarge)
            .padding(horizontal = TvManiacSpacing.small, vertical = TvManiacSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Icon(imageVector = Icons.Outlined.Replay, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WatchHistorySectionPreview() {
    WatchHistorySection(
        watchHistory = previewWatchedState.watchHistory,
        canWatchAgain = true,
        isActive = true,
        labels = previewLabels,
        onAction = {},
    )
}
