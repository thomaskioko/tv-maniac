package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.extensions.pressScale
import com.thomaskioko.tvmaniac.compose.theme.TvManiacElevation
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing

@Composable
public fun ScaleableCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    shape: Shape = MaterialTheme.shapes.small,
    elevation: Dp = TvManiacElevation.large,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cardElevation = CardDefaults.cardElevation(
        defaultElevation = elevation,
        pressedElevation = elevation,
        focusedElevation = elevation,
        hoveredElevation = elevation,
    )
    if (footer == null) {
        Card(
            onClick = onClick,
            modifier = modifier.pressScale(interactionSource),
            shape = shape,
            elevation = cardElevation,
            interactionSource = interactionSource,
            content = content,
        )
    } else {
        Column(
            modifier = modifier
                .pressScale(interactionSource)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        ) {
            Card(shape = shape, elevation = cardElevation) {
                Column(
                    modifier = Modifier.indication(interactionSource, ripple()),
                    content = content,
                )
            }
            footer()
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ScaleableCardPreview() {
    ScaleableCard {
        Text(
            text = "Loki",
            modifier = Modifier.padding(TvManiacSpacing.medium),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ScaleableCardWithFooterPreview() {
    ScaleableCard(
        footer = {
            Text(
                text = "Season 1",
                modifier = Modifier.padding(TvManiacSpacing.xSmall),
            )
        },
    ) {
        Text(
            text = "Loki",
            modifier = Modifier.padding(TvManiacSpacing.medium),
        )
    }
}
