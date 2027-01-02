package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
internal fun SpacingPage(modifier: Modifier = Modifier) {
    PageColumn(modifier = modifier) {
        SpacingRow("none", TvManiacSpacing.none)
        SpacingRow("xxxSmall", TvManiacSpacing.xxxSmall)
        SpacingRow("xxSmall", TvManiacSpacing.xxSmall)
        SpacingRow("xSmall", TvManiacSpacing.xSmall)
        SpacingRow("small", TvManiacSpacing.small)
        SpacingRow("medium", TvManiacSpacing.medium)
        SpacingRow("large", TvManiacSpacing.large)
        SpacingRow("xLarge", TvManiacSpacing.xLarge)
        SpacingRow("xxLarge", TvManiacSpacing.xxLarge)
        SpacingRow("xxxLarge", TvManiacSpacing.xxxLarge)
    }
}

@Composable
private fun SpacingRow(name: String, space: Dp) {
    NamedEntry(name = name, value = space.label()) {
        Box(
            modifier = Modifier
                .size(width = space, height = TvManiacIconSize.medium)
                .background(TvManiacTheme.colorScheme.accent),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SpacingPagePreview() {
    SpacingPage()
}
