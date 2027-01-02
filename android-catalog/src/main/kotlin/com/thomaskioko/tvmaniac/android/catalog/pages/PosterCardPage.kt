package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.PosterCard
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing

@Composable
internal fun PosterCardPage(modifier: Modifier = Modifier) {
    val picture = "android.resource://${LocalContext.current.packageName}/drawable/sample_poster"

    CompositionLocalProvider(LocalInspectionMode provides false) {
        PageColumn(modifier = modifier) {
            CardRow(
                "With a picture" to { PosterCard(imageUrl = picture, title = TITLE) },
                "Without a picture" to { PosterCard(imageUrl = null, title = TITLE) },
            )
            CardRow(
                "In the library" to { PosterCard(imageUrl = picture, title = TITLE, isInLibrary = true) },
                "Another library icon" to {
                    PosterCard(
                        imageUrl = picture,
                        title = TITLE,
                        isInLibrary = true,
                        libraryImageOverlay = Icons.Filled.Star,
                    )
                },
            )
            CardRow(
                "Blurred" to { PosterCard(imageUrl = picture, title = TITLE, blurContent = true) },
                "With a footer" to {
                    PosterCard(
                        imageUrl = picture,
                        title = TITLE,
                        footer = { Text(text = TITLE, style = MaterialTheme.typography.labelMedium) },
                    )
                },
            )
            CardRow(
                "Another shape" to { PosterCard(imageUrl = picture, title = TITLE, shape = MaterialTheme.shapes.large) },
                "Another width" to { PosterCard(imageUrl = picture, title = TITLE, imageWidth = Layout.compactThumbnailWidth) },
            )
            CardRow(
                "Another ratio" to { PosterCard(imageUrl = picture, title = TITLE, aspectRatio = ImageDimens.CastAspect) },
                "Fit in the ratio" to {
                    PosterCard(
                        imageUrl = picture,
                        title = TITLE,
                        aspectRatio = ImageDimens.CastAspect,
                        contentScale = ContentScale.Fit,
                    )
                },
            )
            CardRow(
                "Small icon, no title" to {
                    PosterCard(imageUrl = null, title = null, placeholderIconSize = TvManiacIconSize.medium)
                },
                "Tap or long press" to { PressCard(picture) },
            )
        }
    }
}

@Composable
private fun PressCard(picture: String) {
    var pressed by remember { mutableStateOf(false) }
    PosterCard(
        imageUrl = picture,
        title = TITLE,
        isInLibrary = pressed,
        onClick = { pressed = !pressed },
        onLongClick = { pressed = !pressed },
    )
}

@Composable
private fun CardRow(vararg cards: Pair<String, @Composable () -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium)) {
        cards.forEach { (name, card) ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
            ) {
                Text(text = name, style = MaterialTheme.typography.bodySmall)
                card()
            }
        }
    }
}

private const val TITLE = "Sample Show"

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterCardPagePreview() {
    PosterCardPage()
}
