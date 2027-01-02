package com.thomaskioko.tvmaniac.episodedetail.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.AsyncImageComposable
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.util.LocalBlurUnwatchedEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.rating_votes_count
import com.thomaskioko.tvmaniac.testtags.episodesheet.EpisodeSheetTestTags

internal data class EpisodeDetailInfo(
    val title: String,
    val imageUrl: String?,
    val episodeInfo: String,
    val overview: String? = null,
    val rating: Double? = null,
    val voteCount: Long? = null,
    val isWatched: Boolean = false,
    val playCount: Int? = null,
)

internal data class SheetAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
internal fun EpisodeDetailSheetContent(
    episode: EpisodeDetailInfo,
    modifier: Modifier = Modifier,
    actions: @Composable (ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(EpisodeSheetTestTags.SHEET_TEST_TAG)
            .verticalScroll(rememberScrollState())
            .padding(bottom = TvManiacSpacing.large),
    ) {
        EpisodeDetailHeader(
            imageUrl = episode.imageUrl,
            contentDescription = episode.title,
            isWatched = episode.isWatched,
        )

        EpisodeDetailContentLayout(
            title = episode.title,
            episodeInfo = episode.episodeInfo,
            overview = episode.overview,
            rating = episode.rating,
            voteCount = episode.voteCount,
            playCount = episode.playCount,
        )

        actions?.let {
            Spacer(modifier = Modifier.height(TvManiacSpacing.medium))

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))

            it()
        }
    }
}

@Composable
private fun EpisodeDetailHeader(
    imageUrl: String?,
    contentDescription: String,
    isWatched: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
    ) {
        val placeholderColor = TvManiacTheme.colorScheme.placeholder
        val brush = remember(placeholderColor) {
            Brush.verticalGradient(
                colors = listOf(
                    placeholderColor.copy(alpha = 0.8f),
                    placeholderColor,
                ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Movie,
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = TvManiacTheme.colorScheme.onScrim.copy(alpha = 0.8f),
            )
        }

        AsyncImageComposable(
            model = imageUrl,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            blurContent = LocalBlurUnwatchedEnabled.current && !isWatched,
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = TvManiacSpacing.xSmall)
                .width(32.dp)
                .height(4.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(2.dp),
                ),
        )
    }
}

@Composable
private fun EpisodeDetailContentLayout(
    title: String,
    episodeInfo: String,
    overview: String?,
    rating: Double?,
    voteCount: Long?,
    playCount: Int?,
) {
    Column(
        modifier = Modifier.padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))

        Text(
            text = title,
            modifier = Modifier
                .testTag(EpisodeSheetTestTags.TITLE_TEST_TAG),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = episodeInfo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (playCount != null && playCount > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DoneAll,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )

                Text(
                    modifier = Modifier.testTag(EpisodeSheetTestTags.PLAY_COUNT_TEST_TAG),
                    text = "$playCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        if (rating != null && rating > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )

                val votesText = voteCount?.toInt()?.let { votes ->
                    pluralStringResource(MR.plurals.rating_votes_count.resourceId, votes, votes)
                }
                val ratingText = buildString {
                    append("%.1f".format(rating))
                    votesText?.let { append(" ($it)") }
                }
                Text(
                    text = ratingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        overview?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
