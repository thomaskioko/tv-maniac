package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
public fun PosterPlaceholder(
    modifier: Modifier = Modifier,
    imageSize: Dp = 52.dp,
    title: String? = null,
    titleStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val placeholderColor = TvManiacTheme.colorScheme.placeholder
    val brush = remember(placeholderColor) {
        Brush.verticalGradient(
            colors = listOf(
                placeholderColor.copy(alpha = TvManiacOpacity.strong),
                placeholderColor,
            ),
        )
    }
    ConstraintLayout(
        modifier = modifier
            .fillMaxSize()
            .background(brush),
    ) {
        val (icon, text) = createRefs()

        Icon(
            modifier = Modifier
                .size(imageSize)
                .constrainAs(icon) {
                    centerTo(parent)
                },
            imageVector = Icons.Outlined.Movie,
            contentDescription = title,
            tint = TvManiacTheme.colorScheme.onScrim.copy(alpha = TvManiacOpacity.strong),
        )

        title?.let {
            Text(
                text = it,
                modifier = Modifier
                    .padding(horizontal = TvManiacSpacing.xxSmall)
                    .constrainAs(text) {
                        top.linkTo(icon.bottom)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    },
                style = titleStyle,
                color = TvManiacTheme.colorScheme.onScrim.copy(alpha = TvManiacOpacity.strong),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterPlaceholderPreview() {
    PosterPlaceholder(
        title = "Loki",
        modifier = Modifier
            .width(120.dp)
            .aspectRatio(2 / 3f),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PosterPlaceholderNoTitlePreview() {
    PosterPlaceholder(
        modifier = Modifier
            .width(120.dp)
            .aspectRatio(2 / 3f),
    )
}
