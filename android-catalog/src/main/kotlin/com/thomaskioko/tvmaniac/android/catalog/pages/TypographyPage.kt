package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider

@Composable
internal fun TypographyPage(modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography

    PageColumn(modifier = modifier) {
        StyleRow("displayLarge", typography.displayLarge)
        StyleRow("displayMedium", typography.displayMedium)
        StyleRow("displaySmall", typography.displaySmall)
        StyleRow("headlineLarge", typography.headlineLarge)
        StyleRow("headlineMedium", typography.headlineMedium)
        StyleRow("headlineSmall", typography.headlineSmall)
        StyleRow("titleLarge", typography.titleLarge)
        StyleRow("titleMedium", typography.titleMedium)
        StyleRow("titleSmall", typography.titleSmall)
        StyleRow("bodyLarge", typography.bodyLarge)
        StyleRow("bodyMedium", typography.bodyMedium)
        StyleRow("bodySmall", typography.bodySmall)
        StyleRow("labelLarge", typography.labelLarge)
        StyleRow("labelMedium", typography.labelMedium)
        StyleRow("labelSmall", typography.labelSmall)
    }
}

@Composable
private fun StyleRow(name: String, style: TextStyle) {
    Column {
        Text(text = name, style = style)
        Text(
            text = "${style.fontSize.value.label()} sp, line ${style.lineHeight.value.label()} sp, " +
                "spacing ${style.letterSpacing.value.label()} sp, weight ${style.fontWeight?.weight}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun TypographyPagePreview() {
    TypographyPage()
}
