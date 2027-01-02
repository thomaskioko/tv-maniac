package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.IntOffset
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacMotion
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
internal fun MotionPage(modifier: Modifier = Modifier) {
    PageColumn(modifier = modifier) {
        MotionRow("fast", TvManiacMotion.fastMillis)
        MotionRow("medium", TvManiacMotion.mediumMillis)
        MotionRow("slow", TvManiacMotion.slowMillis)
    }
}

@Composable
private fun MotionRow(name: String, millis: Int) {
    var moved by remember { mutableStateOf(false) }
    val offset by animateDpAsState(
        targetValue = if (moved) TvManiacSpacing.xxxLarge else TvManiacSpacing.none,
        animationSpec = tween(durationMillis = millis),
        label = name,
    )

    Box(
        modifier = Modifier
            .clickable { moved = !moved }
            .padding(vertical = TvManiacSpacing.xSmall),
    ) {
        NamedEntry(name = name, value = "$millis ms") {
            Box(modifier = Modifier.width(TvManiacSpacing.xxxLarge + TvManiacControlSize.small)) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = offset.roundToPx(), y = 0) }
                        .size(TvManiacControlSize.small)
                        .background(TvManiacTheme.colorScheme.accent, MaterialTheme.shapes.small),
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun MotionPagePreview() {
    MotionPage()
}
