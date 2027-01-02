package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.ImageDimens
import com.thomaskioko.tvmaniac.compose.theme.Layout
import com.thomaskioko.tvmaniac.compose.theme.LocalWindowWidthSizeClass
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacControlSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme

@Composable
internal fun SizesPage(modifier: Modifier = Modifier) {
    PageColumn(modifier = modifier) {
        Section("Border")
        BorderRow("thin", TvManiacBorder.thin)
        BorderRow("regular", TvManiacBorder.regular)
        BorderRow("thick", TvManiacBorder.thick)

        Section("Icon")
        IconRow("small", TvManiacIconSize.small)
        IconRow("medium", TvManiacIconSize.medium)
        IconRow("large", TvManiacIconSize.large)

        Section("Control")
        ControlRow("small", TvManiacControlSize.small)
        ControlRow("medium", TvManiacControlSize.medium)
        ControlRow("large", TvManiacControlSize.large)

        Section("Compact window")
        LayoutRows(WindowWidthSizeClass.Compact)

        Section("Medium window")
        LayoutRows(WindowWidthSizeClass.Medium)

        Section("Expanded window")
        LayoutRows(WindowWidthSizeClass.Expanded)

        Section("Image")
        NamedEntry("posterAspect", ImageDimens.PosterAspect.label())
        NamedEntry("backdropAspect", ImageDimens.BackdropAspect.label())
        NamedEntry("castAspect", ImageDimens.CastAspect.label())
        NamedEntry("gridItemSpacing", ImageDimens.GridItemSpacing.label())
        NamedEntry("heroDefaultHeight", ImageDimens.HeroDefaultHeight.label())
        NamedEntry("heroShowDetailsHeight", ImageDimens.HeroShowDetailsHeight.label())
        NamedEntry("heroProfileHeight", ImageDimens.HeroProfileHeight.label())
        NamedEntry("heroCollapsedHeight", ImageDimens.HeroCollapsedHeight.label())
    }
}

@Composable
private fun BorderRow(name: String, width: Dp) {
    NamedEntry(name = name, value = width.label()) {
        Box(
            modifier = Modifier
                .size(TvManiacControlSize.small)
                .border(width, TvManiacTheme.colorScheme.accent),
        )
    }
}

@Composable
private fun IconRow(name: String, size: Dp) {
    NamedEntry(name = name, value = size.label()) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
private fun ControlRow(name: String, size: Dp) {
    NamedEntry(name = name, value = size.label()) {
        Box(
            modifier = Modifier
                .size(size)
                .background(TvManiacTheme.colorScheme.accent, MaterialTheme.shapes.small),
        )
    }
}

@Composable
private fun LayoutRows(windowWidth: WindowWidthSizeClass) {
    CompositionLocalProvider(LocalWindowWidthSizeClass provides windowWidth) {
        NamedEntry("bodyMargin", Layout.bodyMargin.label())
        NamedEntry("gutter", Layout.gutter.label())
        NamedEntry("posterColumns", Layout.posterColumns.toString())
        NamedEntry("posterWidth", Layout.posterWidth.label())
        NamedEntry("backdropCardWidth", Layout.backdropCardWidth.label())
        NamedEntry("castCardWidth", Layout.castCardWidth.label())
        NamedEntry("compactThumbnailWidth", Layout.compactThumbnailWidth.label())
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SizesPagePreview() {
    SizesPage()
}
