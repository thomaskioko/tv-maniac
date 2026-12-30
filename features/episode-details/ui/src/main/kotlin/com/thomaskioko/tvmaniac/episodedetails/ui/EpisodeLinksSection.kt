package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.episodedetails.presenter.AdjacentSeasonModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags

@Composable
internal fun EpisodeLinksSection(
    seasonLink: String,
    adjacentSeason: AdjacentSeasonModel?,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        if (seasonLink.isNotEmpty()) {
            LinkRow(
                label = seasonLink,
                leading = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                },
                onClick = { onAction(EpisodeDetailsAction.SeasonClicked) },
                modifier = Modifier.testTag(EpisodeDetailsTestTags.SEASON_LINK_TEST_TAG),
            )
        }

        adjacentSeason?.let {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cardColor,
                border = faintBorder,
            ) {
                LinkRow(
                    label = it.label,
                    leading = { EpisodeIconTile(icon = Icons.Outlined.Layers) },
                    onClick = { onAction(EpisodeDetailsAction.AdjacentSeasonClicked) },
                    modifier = Modifier.testTag(EpisodeDetailsTestTags.ADJACENT_SEASON_TEST_TAG),
                    horizontalPadding = true,
                )
            }
        }
    }
}

@Composable
private fun LinkRow(
    label: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = TvManiacSpacing.xxLarge)
            .padding(
                horizontal = if (horizontalPadding) TvManiacSpacing.small else TvManiacSpacing.none,
                vertical = TvManiacSpacing.small,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        leading()
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeLinksSectionPreview() {
    EpisodeLinksSection(
        seasonLink = previewState.seasonLink,
        adjacentSeason = previewLastEpisodeState.adjacentSeason,
        onAction = {},
    )
}
