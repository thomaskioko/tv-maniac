package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
public fun CastCard(
    profileUrl: String?,
    name: String,
    characterName: String,
    modifier: Modifier = Modifier,
    episodeCount: String? = null,
    width: Dp = ImageType.Cast.width,
    height: Dp = width / ImageType.Cast.aspect,
    maxLines: Int = 1,
    onClick: () -> Unit = {},
) {
    ScaleableCard(
        onClick = onClick,
        modifier = modifier,
        footer = {
            CastDetails(
                name = name,
                characterName = characterName,
                episodeCount = episodeCount,
                maxLines = maxLines,
                modifier = Modifier.width(width),
            )
        },
    ) {
        Box(modifier = Modifier.size(width = width, height = height)) {
            CastPlaceholder(
                modifier = Modifier.fillMaxSize(),
                imageUrl = profileUrl,
            )

            AsyncImageComposable(
                model = profileUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
public fun CastPlaceholder(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (imageUrl.isNullOrEmpty()) {
        Box(
            modifier = modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TvManiacTheme.colorScheme.placeholder.copy(alpha = TvManiacOpacity.strong),
                            TvManiacTheme.colorScheme.placeholder,
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(52.dp),
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = TvManiacTheme.colorScheme.onScrim.copy(alpha = TvManiacOpacity.strong),
            )
        }
    }
}

@Composable
private fun CastDetails(
    name: String,
    characterName: String,
    episodeCount: String?,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = TvManiacSpacing.xSmall)) {
        CastDetailsLine(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
        )
        CastDetailsLine(
            text = characterName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLines,
        )
        episodeCount?.let {
            CastDetailsLine(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = maxLines,
            )
        }
    }
}

@Composable
private fun CastDetailsLine(
    text: String,
    style: TextStyle,
    color: Color,
    maxLines: Int,
) {
    Text(
        text = text,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CastCardPreview() {
    Row(horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall)) {
        CastCard(
            profileUrl = "/loki.jpg",
            name = "Tom Hiddleston",
            characterName = "Loki",
            episodeCount = "12 Episodes",
        )
        CastCard(
            profileUrl = "/sylvie.jpg",
            name = "Sophia Di Martino",
            characterName = "Sylvie",
        )
        CastCard(
            profileUrl = null,
            name = "Owen Wilson",
            characterName = "Mobius M. Mobius",
            episodeCount = "12 Episodes",
        )
    }
}
