package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenu
import com.thomaskioko.tvmaniac.compose.components.EpisodeRowMenuItem
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.LocalLandscapeWidthScale
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun NextEpisodeCard(
    episode: NextEpisodeUiModel,
    onClick: () -> Unit,
    onMenuItemClick: (EpisodeMenuItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val menuItems = episode.menuItems.map { model ->
        EpisodeRowMenuItem(model.item.name, model.label, model.isDestructive, model.startsGroup) { onMenuItemClick(model.item) }
    }.toImmutableList()

    EpisodeRowMenu(episodeId = episode.episodeId, items = menuItems, onClick = onClick) { gestures, _ ->
        Card(
            modifier = modifier
                .width(300.dp * LocalLandscapeWidthScale.current)
                .height(160.dp * LocalLandscapeWidthScale.current),
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = TvManiacElevation.medium),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(gestures)
                    .testTag(DiscoverTestTags.upNextCard(episode.showId)),
            ) {
                AsyncImageComposable(
                    model = episode.imageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.small),
                    contentScale = ContentScale.Crop,
                    blurContent = LocalBlurUnwatchedEnabled.current,
                )

                val scrimColor = TvManiacTheme.colorScheme.scrim
                val brush = remember(scrimColor) {
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            scrimColor.copy(alpha = 0.7f),
                        ),
                        startY = 0f,
                        endY = 400f,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(TvManiacSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
                ) {
                    Text(
                        text = episode.showName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = episode.episodeNumberFormatted,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }

                episode.runtime?.let { runtime ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(TvManiacSpacing.xSmall)
                            .background(
                                scrimColor.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small,
                            )
                            .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxxSmall),
                    ) {
                        Text(
                            text = runtime,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun NextEpisodeCardPreview() {
    NextEpisodeCard(
        modifier = Modifier.wrapContentSize(),
        episode = NextEpisodeUiModel(
            showId = 1L,
            showName = "The Walking Dead: Daryl Dixon",
            imageUrl = "/still.jpg",
            episodeId = 123L,
            episodeTitle = "L'âme Perdue",
            episodeNumberFormatted = "S02E01",
            seasonId = 1L,
            seasonNumber = 2,
            episodeNumber = 1,
            runtime = "45 min",
            overview = "Daryl washes ashore in France and struggles to piece together how he got there and why.",
            isNew = true,
        ),
        onClick = {},
        onMenuItemClick = {},
    )
}
