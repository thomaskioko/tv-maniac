package com.thomaskioko.tvmaniac.android.catalog

import androidx.compose.runtime.Composable
import com.thomaskioko.tvmaniac.android.catalog.pages.ColorsPage
import com.thomaskioko.tvmaniac.android.catalog.pages.GradientsPage
import com.thomaskioko.tvmaniac.android.catalog.pages.MotionPage
import com.thomaskioko.tvmaniac.android.catalog.pages.OpacityPage
import com.thomaskioko.tvmaniac.android.catalog.pages.PosterCardPage
import com.thomaskioko.tvmaniac.android.catalog.pages.ShadowsPage
import com.thomaskioko.tvmaniac.android.catalog.pages.ShapesPage
import com.thomaskioko.tvmaniac.android.catalog.pages.SizesPage
import com.thomaskioko.tvmaniac.android.catalog.pages.SpacingPage
import com.thomaskioko.tvmaniac.android.catalog.pages.TypographyPage

internal enum class CatalogPage(
    val title: String,
    val content: @Composable () -> Unit,
) {
    Colors("Colors", { ColorsPage() }),
    Typography("Typography", { TypographyPage() }),
    Spacing("Spacing", { SpacingPage() }),
    Shapes("Shapes", { ShapesPage() }),
    Sizes("Sizes", { SizesPage() }),
    Opacity("Opacity", { OpacityPage() }),
    Motion("Motion", { MotionPage() }),
    Gradients("Gradients", { GradientsPage() }),
    Shadows("Shadows", { ShadowsPage() }),
    PosterCard("Poster Card", { PosterCardPage() }),
}
