package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.compose.theme.full
import com.thomaskioko.tvmaniac.design.tokens.RadiusTokens

@Composable
internal fun ShapesPage(modifier: Modifier = Modifier) {
    val shapes = MaterialTheme.shapes

    PageColumn(modifier = modifier) {
        ShapeRow("small", RadiusTokens.SMALL, shapes.small)
        ShapeRow("medium", RadiusTokens.MEDIUM, shapes.medium)
        ShapeRow("large", RadiusTokens.LARGE, shapes.large)
        ShapeRow("extraLarge", RadiusTokens.EXTRA_LARGE, shapes.extraLarge)
        ShapeRow("full", RadiusTokens.FULL, shapes.full)
    }
}

@Composable
private fun ShapeRow(name: String, radius: Float, shape: Shape) {
    NamedEntry(name = name, value = "${radius.label()} dp") {
        Box(
            modifier = Modifier
                .size(TvManiacControlSize.large)
                .background(TvManiacTheme.colorScheme.accent, shape),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShapesPagePreview() {
    ShapesPage()
}
