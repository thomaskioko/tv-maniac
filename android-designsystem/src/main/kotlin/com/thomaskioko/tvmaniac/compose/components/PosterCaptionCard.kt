package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.sp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_in_library
import com.thomaskioko.tvmaniac.i18n.cd_show_score

@Composable
public fun PosterCaptionCard(
    imageUrl: String?,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    score: Double? = null,
    date: String? = null,
    imageWidth: Dp = ImageType.Poster.width,
    isInLibrary: Boolean = false,
    libraryImageOverlay: ImageVector = Icons.Filled.Bookmarks,
) {
    val scoreText = score?.let { "%.1f".format(LocalConfiguration.current.locales[0], it) }
    val spokenText = listOfNotNull(
        title,
        date ?: scoreText?.let { stringResource(MR.strings.cd_show_score.resourceId, it) },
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
            Text(
                text = title,
                modifier = Modifier.padding(top = TvManiacSpacing.xSmall),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = TITLE_LINES,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Caption(text = date ?: scoreText.orEmpty(), hasStar = date == null && scoreText != null)
        },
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
                modifier = Modifier.size(with(LocalDensity.current) { STAR_SIZE.toDp() }),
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
private const val MUTED_ALPHA = 0.7f
private val STAR_SIZE = 12.sp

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
