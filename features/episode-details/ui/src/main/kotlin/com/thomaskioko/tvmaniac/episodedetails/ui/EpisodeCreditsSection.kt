package com.thomaskioko.tvmaniac.episodedetails.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.CastCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeCreditModel
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsAction
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodeDetailsLabels
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import kotlinx.collections.immutable.ImmutableList

private const val LARGE_FONT_SCALE = 1.5f
private const val LARGE_FONT_CARD_SCALE = 1.5f

@Composable
internal fun EpisodeCreditsSection(
    cast: ImmutableList<EpisodeCreditModel>,
    crew: ImmutableList<EpisodeCreditModel>,
    labels: EpisodeDetailsLabels,
    onAction: (EpisodeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
    ) {
        if (cast.isNotEmpty()) {
            CastSection(title = labels.cast, cast = cast, onAction = onAction)
        }

        if (crew.isNotEmpty()) {
            CrewSection(title = labels.crew, crew = crew)
        }
    }
}

@Composable
private fun CastSection(
    title: String,
    cast: ImmutableList<EpisodeCreditModel>,
    onAction: (EpisodeDetailsAction) -> Unit,
) {
    val isLargeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

    Column(verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall)) {
        EpisodeSectionTitle(title = title, modifier = Modifier.padding(horizontal = TvManiacSpacing.medium))

        LazyRow(
            contentPadding = PaddingValues(horizontal = TvManiacSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        ) {
            items(items = cast, key = { it.id }) { person ->
                CastCard(
                    profileUrl = person.profileUrl,
                    name = person.name,
                    characterName = person.role,
                    width = if (isLargeText) ImageType.Cast.width * LARGE_FONT_CARD_SCALE else ImageType.Cast.width,
                    maxLines = if (isLargeText) Int.MAX_VALUE else 1,
                    onClick = { onAction(EpisodeDetailsAction.PersonClicked(person.id)) },
                    modifier = Modifier.testTag(EpisodeDetailsTestTags.castCard(person.id)),
                )
            }
        }
    }
}

@Composable
private fun CrewSection(
    title: String,
    crew: ImmutableList<EpisodeCreditModel>,
) {
    Column(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        EpisodeSectionTitle(title = title)

        crew.groupBy { it.role }.forEach { (job, people) ->
            Text(
                text = "$job: ${people.joinToString { it.name }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun EpisodeCreditsSectionPreview() {
    EpisodeCreditsSection(
        cast = previewState.cast,
        crew = previewState.crew,
        labels = previewLabels,
        onAction = {},
    )
}
