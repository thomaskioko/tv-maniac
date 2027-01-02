package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.theme.ImageType
import com.thomaskioko.tvmaniac.compose.theme.LocalPosterCornerRadius
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.util.LocalHapticFeedbackEnabled
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_show_poster
import com.thomaskioko.tvmaniac.testtags.component.DesignComponentTestTags

@Composable
public fun PosterCard(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    title: String? = null,
    imageWidth: Dp = ImageType.Poster.width,
    aspectRatio: Float = ImageType.Poster.aspect,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = RoundedCornerShape(LocalPosterCornerRadius.current),
    isInLibrary: Boolean = false,
    libraryImageOverlay: ImageVector = Icons.Filled.Bookmarks,
    blurContent: Boolean = false,
    placeholderIconSize: Dp = 52.dp,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    PosterCard(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        shape = shape,
        imageWidth = imageWidth,
        footer = footer,
        content = {
            Box {
                PosterPlaceholder(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .align(Alignment.Center),
                    imageSize = placeholderIconSize,
                    title = title,
                )

                AsyncImageComposable(
                    model = imageUrl,
                    contentScale = contentScale,
                    contentDescription = title?.let {
                        stringResource(
                            MR.strings.cd_show_poster.resourceId,
                            title,
                        )
                    },
                    aspectRatio = aspectRatio,
                    modifier = Modifier.fillMaxWidth(),
                    blurContent = blurContent,
                )

                if (isInLibrary) {
                    LibraryOverlay(
                        libraryImageOverlay = libraryImageOverlay,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        },
    )
}

@Composable
private fun LibraryOverlay(
    libraryImageOverlay: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopEnd,
    ) {
        Icon(
            imageVector = libraryImageOverlay,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .padding(TvManiacSpacing.xSmall)
                .size(20.dp)
                .testTag(DesignComponentTestTags.POSTER_LIBRARY_MARK_TEST_TAG),
        )
    }
}

@Composable
internal fun PosterCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    imageWidth: Dp = ImageType.Poster.width,
    shape: Shape = RectangleShape,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val elevation = CardDefaults.cardElevation(defaultElevation = TvManiacElevation.medium)
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    if (footer != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Column(
            modifier = modifier
                .width(imageWidth)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
        ) {
            Card(modifier = Modifier.width(imageWidth), shape = shape, elevation = elevation, colors = colors) {
                Box(modifier = Modifier.indication(interactionSource, ripple())) {
                    content()
                }
            }
            footer()
        }
    } else if (onLongClick == null) {
        Card(
            onClick = onClick,
            modifier = modifier.width(imageWidth),
            shape = shape,
            elevation = elevation,
            colors = colors,
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier.width(imageWidth),
            shape = shape,
            elevation = elevation,
            colors = colors,
        ) {
            Box(
                modifier = Modifier.combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current,
                ),
            ) {
                content()
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCardPreview() {
    PosterCard(
        imageUrl = "",
        title = "Loki",
        modifier = Modifier
            .width(100.dp)
            .aspectRatio(0.8f),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCardWithLibraryOverlayPreview() {
    PosterCard(
        imageUrl = "",
        title = "Loki",
        isInLibrary = true,
        modifier = Modifier
            .width(100.dp)
            .aspectRatio(0.8f),
    )
}
