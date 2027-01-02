package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
internal fun OpacityPage(modifier: Modifier = Modifier) {
    PageColumn(modifier = modifier) {
        OpacityRow("faint", TvManiacOpacity.faint)
        OpacityRow("subtle", TvManiacOpacity.subtle)
        OpacityRow("light", TvManiacOpacity.light)
        OpacityRow("half", TvManiacOpacity.half)
        OpacityRow("muted", TvManiacOpacity.muted)
        OpacityRow("strong", TvManiacOpacity.strong)
        OpacityRow("heavy", TvManiacOpacity.heavy)
    }
}

@Composable
private fun OpacityRow(name: String, opacity: Float) {
    NamedEntry(name = name, value = opacity.label()) {
        SamplePicture {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(TvManiacTheme.colorScheme.scrim.copy(alpha = opacity)),
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun OpacityPagePreview() {
    OpacityPage()
}
