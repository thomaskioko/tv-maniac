package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.LocalPosterCornerRadius
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_in_library
import com.thomaskioko.tvmaniac.i18n.cd_show_score
import com.thomaskioko.tvmaniac.i18n.cd_show_starts

@Composable
public fun PosterCaptionCard(
    imageUrl: String?,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    score: Double? = null,
    date: String? = null,
    year: String? = null,
    imageWidth: Dp = ImageType.Poster.width,
    isInLibrary: Boolean = false,
    libraryImageOverlay: ImageVector = Icons.Filled.Bookmarks,
) {
    val scoreText = score?.let { "%.1f".format(LocalConfiguration.current.locales[0], it) }
    val spokenText = listOfNotNull(
        title,
        date?.let { stringResource(MR.strings.cd_show_starts.resourceId, it) }
            ?: year
            ?: scoreText?.let { stringResource(MR.strings.cd_show_score.resourceId, it) },
        if (isInLibrary) stringResource(MR.strings.cd_in_library.resourceId) else null,
    ).joinToString()

    PosterCard(
        imageUrl = imageUrl,
        onClick = onClick,
        imageWidth = imageWidth,
        isInLibrary = isInLibrary,
        libraryImageOverlay = libraryImageOverlay,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spokenText
            role = Role.Button
            onClick {
                onClick()
                true
            }
        },
        footer = {
            Box {
                CaptionSpace()
                Column {
                    Text(
                        text = title,
                        modifier = Modifier.padding(top = TvManiacSpacing.xSmall),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = TITLE_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                    (date ?: year ?: scoreText)?.let { Caption(text = it, hasStar = date == null && year == null) }
                }
            }
        },
    )
}

@Composable
internal fun PosterCaptionLoadingCard(modifier: Modifier = Modifier) {
    PosterCaptionSpace(modifier = modifier) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ImageType.Poster.aspect),
            shape = RoundedCornerShape(LocalPosterCornerRadius.current),
        )
    }
}

@Composable
internal fun PosterCaptionSpace(
    modifier: Modifier = Modifier,
    poster: @Composable () -> Unit = {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ImageType.Poster.aspect),
        )
    },
) {
    Column(modifier = modifier.width(ImageType.Poster.width).clearAndSetSemantics {}) {
        poster()
        CaptionSpace()
    }
}

@Composable
private fun CaptionSpace() {
    Text(
        text = "",
        modifier = Modifier.padding(top = TvManiacSpacing.xSmall + TvManiacSpacing.xxSmall),
        style = MaterialTheme.typography.bodySmall,
        minLines = TITLE_LINES + 1,
    )
}

@Composable
private fun Caption(text: String, hasStar: Boolean) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = MUTED_ALPHA)

    Row(
        modifier = Modifier.padding(top = TvManiacSpacing.xxSmall),
        horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasStar) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodySmall.fontSize.toDp() }),
                tint = muted,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val TITLE_LINES = 2
private const val MUTED_ALPHA = 0.85f

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCaptionCardPreview() {
    PosterCaptionCard(
        imageUrl = null,
        title = "The Walking Dead: Daryl Dixon",
        onClick = {},
        score = 7.5,
        isInLibrary = true,
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCaptionLoadingCardPreview() {
    PosterCaptionLoadingCard()
}
