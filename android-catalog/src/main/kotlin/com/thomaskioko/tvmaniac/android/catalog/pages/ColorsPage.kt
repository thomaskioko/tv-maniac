package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.LabelColors
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.design.tokens.ColorTokens

@Composable
internal fun ColorsPage(modifier: Modifier = Modifier) {
    val material = MaterialTheme.colorScheme
    val brand = TvManiacTheme.colorScheme

    Column(
        modifier = modifier.padding(TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        Section("Theme")
        ColorRow("primary", material.primary)
        ColorRow("primaryContainer", material.primaryContainer)
        ColorRow("onPrimary", material.onPrimary)
        ColorRow("secondary", material.secondary)
        ColorRow("onSecondary", material.onSecondary)
        ColorRow("error", material.error)
        ColorRow("onError", brand.onError)
        ColorRow("background", material.background)
        ColorRow("onBackground", material.onBackground)
        ColorRow("surface", material.surface)
        ColorRow("onSurface", material.onSurface)
        ColorRow("surfaceVariant", material.surfaceVariant)
        ColorRow("onSurfaceVariant", material.onSurfaceVariant)
        ColorRow("outline", material.outline)
        ColorRow("accent", brand.accent)
        ColorRow("onAccent", brand.onAccent)
        ColorRow("buttonBackground", brand.buttonBackground)
        ColorRow("onButtonBackground", brand.onButtonBackground)

        Section("Shared")
        ColorRow("success", brand.success)
        ColorRow("onSuccess", brand.onSuccess)
        ColorRow("syncing", brand.syncing)
        ColorRow("grey", brand.grey)
        ColorRow("placeholder", brand.placeholder)
        ColorRow("pageIndicator", brand.pageIndicator)
        ColorRow("shadow", brand.shadow)
        ColorRow("scrim", brand.scrim)
        ColorRow("onScrim", brand.onScrim)

        Section("Status")
        ColorRow("error", Color(ColorTokens.STATUS_ERROR))
        ColorRow("warning", Color(ColorTokens.STATUS_WARNING))
        ColorRow("success", Color(ColorTokens.STATUS_SUCCESS))
        ColorRow("info", Color(ColorTokens.STATUS_INFO))
        ColorRow("syncing", Color(ColorTokens.STATUS_SYNCING))
        ColorRow("content", Color(ColorTokens.STATUS_CONTENT))

        Section("Labels")
        LabelRow("green", brand.greenLabel)
        LabelRow("blue", brand.blueLabel)
        LabelRow("orange", brand.orangeLabel)

        Section("Chrome")
        ColorRow("highlight", Color(ColorTokens.CHROME_HIGHLIGHT))
        ColorRow("base", Color(ColorTokens.CHROME_BASE))
        ColorRow("shade", Color(ColorTokens.CHROME_SHADE))
    }
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = TvManiacSpacing.medium),
    )
}

@Composable
private fun ColorRow(name: String, color: Color) {
    EntryRow(value = color.hex()) {
        Box(
            modifier = Modifier
                .size(TvManiacControlSize.small)
                .background(color, MaterialTheme.shapes.small)
                .border(TvManiacBorder.thin, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
        )
        Text(text = name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LabelRow(name: String, colors: LabelColors) {
    EntryRow(value = "${colors.content.hex()} on ${colors.container.hex()}") {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = colors.content,
            modifier = Modifier
                .background(colors.container, MaterialTheme.shapes.small)
                .padding(horizontal = TvManiacSpacing.xSmall, vertical = TvManiacSpacing.xxSmall),
        )
    }
}

@Composable
private fun EntryRow(value: String, sample: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) { sample() }
        Text(text = value, style = MaterialTheme.typography.bodySmall)
    }
}

private fun Color.hex(): String = "#%06X".format(toArgb() and 0xFFFFFF)

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ColorsPagePreview() {
    ColorsPage()
}
