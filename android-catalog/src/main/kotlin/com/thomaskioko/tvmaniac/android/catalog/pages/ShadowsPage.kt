package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing

@Composable
internal fun ShadowsPage(modifier: Modifier = Modifier) {
    PageColumn(modifier = modifier) {
        ElevationRow("small", TvManiacElevation.small)
        ElevationRow("medium", TvManiacElevation.medium)
        ElevationRow("large", TvManiacElevation.large)
    }
}

@Composable
private fun ElevationRow(name: String, elevation: Dp) {
    NamedEntry(name = name, value = elevation.label()) {
        Surface(
            modifier = Modifier
                .padding(TvManiacSpacing.small)
                .size(TvManiacControlSize.large),
            shape = MaterialTheme.shapes.medium,
            shadowElevation = elevation,
            content = {},
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ShadowsPagePreview() {
    ShadowsPage()
}
