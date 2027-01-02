package com.thomaskioko.tvmaniac.ui.upcoming

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.components.BoxTextItems
import com.thomaskioko.tvmaniac.compose.components.EmptyStateView
import com.thomaskioko.tvmaniac.compose.components.LoadingIndicator
import com.thomaskioko.tvmaniac.compose.components.PosterPlaceholder
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.LocalPosterCornerRadius
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_upcoming_empty
import com.thomaskioko.tvmaniac.i18n.resolve
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingAction
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingGroup
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingPresenter
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingShowClicked
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingShowUiModel
import com.thomaskioko.tvmaniac.presentation.upcoming.UpcomingState
import com.thomaskioko.tvmaniac.testtags.upcoming.UpcomingTestTags
import io.github.thomaskioko.codegen.annotations.TabUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@TabUi(presenter = UpcomingPresenter::class, parentScope = ActivityScope::class)
@Composable
public fun UpcomingScreen(
    presenter: UpcomingPresenter,
    modifier: Modifier = Modifier,
) {
    val state by presenter.state.collectAsState()

    UpcomingScreen(
        state = state,
        modifier = modifier,
        onAction = presenter::dispatch,
    )
}

@Composable
internal fun UpcomingScreen(
    state: UpcomingState,
    onAction: (UpcomingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(UpcomingTestTags.SCREEN_TEST_TAG),
    ) {
        when {
            state.isLoading -> LoadingIndicator(modifier = Modifier.fillMaxSize())
            state.isEmpty -> EmptyStateView(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag(UpcomingTestTags.EMPTY_STATE_TEST_TAG),
                imageVector = Icons.Outlined.CalendarMonth,
                title = MR.strings.label_upcoming_empty.resolve(LocalContext.current),
            )
            else -> UpcomingList(groups = state.groups, onAction = onAction)
        }
    }
}

@Composable
private fun UpcomingList(
    groups: ImmutableList<UpcomingGroup>,
    onAction: (UpcomingAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(UpcomingTestTags.LIST_TEST_TAG),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.xSmall),
    ) {
        groups.forEach { group ->
            item(key = group.title, contentType = "GroupTitle") {
                BoxTextItems(
                    title = group.title,
                    modifier = Modifier
                        .animateItem()
                        .padding(vertical = TvManiacSpacing.small)
                        .testTag(UpcomingTestTags.groupTitle(group.title))
                        .semantics(mergeDescendants = true) { heading() },
                )
            }

            items(items = group.shows, key = { it.showId }, contentType = { "UpcomingShow" }) { show ->
                UpcomingShowRow(
                    show = show,
                    onClick = { onAction(UpcomingShowClicked(show.showId)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        item { Spacer(modifier = Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun UpcomingShowRow(
    show: UpcomingShowUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .semantics { contentDescription = show.contentDescription }
            .testTag(UpcomingTestTags.showRow(show.showId)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = TvManiacSpacing.small, vertical = TvManiacSpacing.xSmall)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .aspectRatio(ImageType.Poster.aspect)
                    .clip(RoundedCornerShape(LocalPosterCornerRadius.current)),
            ) {
                PosterPlaceholder(imageSize = 20.dp)
                AsyncImageComposable(
                    model = show.posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            ) {
                Text(
                    text = show.showName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = show.episodeText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DaysLeft(daysNumber = show.daysNumber, daysText = show.daysText)
        }
    }
}

@Composable
private fun DaysLeft(daysNumber: String?, daysText: String) {
    Column(
        modifier = Modifier.widthIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        daysNumber?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = daysText,
            style = MaterialTheme.typography.labelMedium,
            color = if (daysNumber == null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun UpcomingScreenPreview(
    @PreviewParameter(UpcomingStatePreviewParameterProvider::class)
    state: UpcomingState,
) {
    UpcomingScreen(state = state, onAction = {})
}

private class UpcomingStatePreviewParameterProvider : PreviewParameterProvider<UpcomingState> {
    override val values: Sequence<UpcomingState> = sequenceOf(
        UpcomingState(),
        UpcomingState(isLoading = false),
        UpcomingState(
            isLoading = false,
            groups = persistentListOf(
                UpcomingGroup(
                    title = "This Week",
                    shows = persistentListOf(
                        UpcomingShowUiModel(
                            showId = 1,
                            showName = "Severance",
                            posterUrl = null,
                            episodeText = "S03E01 · Fri, Jan 15 · 03:00",
                            daysNumber = null,
                            daysText = "Tomorrow",
                            contentDescription = "Severance",
                        ),
                    ),
                ),
                UpcomingGroup(
                    title = "February",
                    shows = persistentListOf(
                        UpcomingShowUiModel(
                            showId = 2,
                            showName = "3 Body Problem",
                            posterUrl = null,
                            episodeText = "S02E01 - E06 · Thu, Feb 4",
                            daysNumber = "21",
                            daysText = "days",
                            contentDescription = "3 Body Problem",
                        ),
                    ),
                ),
            ),
        ),
    )
}
