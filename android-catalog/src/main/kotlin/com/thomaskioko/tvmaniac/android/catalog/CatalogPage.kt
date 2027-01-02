package com.thomaskioko.tvmaniac.android.catalog

import androidx.compose.runtime.Composable
import com.thomaskioko.tvmaniac.android.catalog.pages.ColorsPage

internal enum class CatalogPage(
    val title: String,
    val content: @Composable () -> Unit,
) {
    Colors("Colors", { ColorsPage() }),
}
