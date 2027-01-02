package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.TvManiacGradient
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.design.tokens.GradientStop
import com.thomaskioko.tvmaniac.design.tokens.GradientTokens

@Composable
internal fun GradientsPage(modifier: Modifier = Modifier) {
    val color = TvManiacTheme.colorScheme.scrim

    PageColumn(modifier = modifier) {
        GradientRow(name = "image", stops = GradientTokens.image, brush = TvManiacGradient.image(color))
        GradientRow(name = "posterWall", stops = GradientTokens.posterWall, brush = TvManiacGradient.posterWall(color))
        GradientRow(name = "collage", stops = GradientTokens.collage, brush = TvManiacGradient.collage(color))
    }
}

@Composable
private fun GradientRow(name: String, stops: List<GradientStop>, brush: Brush) {
    NamedEntry(name = name, value = stops.joinToString("\n") { "${it.opacity.label()} at ${it.position.label()}" }) {
        SamplePicture(width = Layout.posterWidth) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(brush),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun GradientsPagePreview() {
    GradientsPage()
}
