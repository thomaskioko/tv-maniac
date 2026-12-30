package com.thomaskioko.tvmaniac.discover.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.BoxTextItems
import com.thomaskioko.tvmaniac.compose.components.KeepRowAtStart
import com.thomaskioko.tvmaniac.compose.components.PosterEpisodeCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.i18n.str_more
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
internal fun NextEpisodesSection(
    title: String,
    modifier: Modifier = Modifier,
    nextEpisodes: ImmutableList<NextEpisodeUiModel>,
    onEpisodeClick: (NextEpisodeUiModel) -> Unit,
    onEpisodeLongClick: (NextEpisodeUiModel) -> Unit,
    onSeeAllClick: () -> Unit = {},
) {
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = nextEpisodes.isNotEmpty(),
        ) {
            Column {
                BoxTextItems(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = TvManiacSpacing.medium),
                    title = title,
                    label = MR.strings.str_more.resolve(LocalContext.current),
                    onMoreClicked = onSeeAllClick,
                    moreModifier = Modifier.testTag(DiscoverTestTags.moreButton(DiscoverTestTags.ROW_KEY_UP_NEXT)),
                )

                val lazyListState = rememberLazyListState()

                KeepRowAtStart(rowState = lazyListState, firstCardKey = nextEpisodes.firstOrNull()?.listKey)

                LazyRow(
                    state = lazyListState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState, SnapPosition.Start),
                    contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
                ) {
                    items(
                        items = nextEpisodes,
                        key = { episode -> episode.listKey },
                        contentType = { "NextEpisode" },
                    ) { episode ->
                        PosterEpisodeCard(
                            showName = episode.showName,
                            episodeNumber = episode.episodeNumberFormatted,
                            imageUrl = episode.imageUrl,
                            runtime = episode.runtime,
                            testTag = DiscoverTestTags.upNextCard(episode.showId),
                            onClick = { onEpisodeClick(episode) },
                            onLongClick = { onEpisodeLongClick(episode) },
                        )
                    }
                }
            }
        }
    }
}

private val NextEpisodeUiModel.listKey: String
    get() = "next_episode_${showId}_$episodeId"

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun NextEpisodesSectionPreview() {
    NextEpisodesSection(
        title = "Up Next",
        nextEpisodes = persistentListOf(
            NextEpisodeUiModel(
                showId = 1L,
                showName = "The Walking Dead: Daryl Dixon",
                imageUrl = "/still1.jpg",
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
            NextEpisodeUiModel(
                showId = 2L,
                showName = "Wednesday",
                imageUrl = "/still1.jpg",
                episodeId = 124L,
                episodeTitle = "Wednesday's Child Is Full of Woe",
                episodeNumberFormatted = "S02E02",
                seasonId = 2L,
                seasonNumber = 2,
                episodeNumber = 2,
                runtime = "50 min",
                overview = "Wednesday arrives at Nevermore Academy and immediately gets off on the wrong foot.",
                isNew = false,
            ),
            NextEpisodeUiModel(
                showId = 3L,
                showName = "House of the Dragon",
                imageUrl = "/still1.jpg",
                episodeId = 125L,
                episodeTitle = "The Heirs of the Dragon",
                episodeNumberFormatted = "S03E01",
                seasonId = 3L,
                seasonNumber = 3,
                episodeNumber = 1,
                runtime = "66 min",
                overview = "King Viserys hosts a tournament to celebrate the birth of his second child.",
                isNew = true,
            ),
        ),
        onEpisodeClick = {},
        onEpisodeLongClick = {},
    )
}
