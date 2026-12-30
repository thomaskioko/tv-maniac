package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.i18n.resolve
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val THEME_GRID_COLUMNS = 3

@Composable
public fun ThemeGrid(
    themes: ImmutableList<Theme>,
    selectedTheme: Theme,
    onThemeSelected: (Theme) -> Unit,
    swatchTestTag: (Theme) -> String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        themes.chunked(THEME_GRID_COLUMNS).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
            ) {
                row.forEach { theme ->
                    ThemePreviewSwatch(
                        theme = theme,
                        displayName = theme.displayNameKey.resourceId.resolve(context),
                        isSelected = theme == selectedTheme,
                        onClick = { onThemeSelected(theme) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(swatchTestTag(theme)),
                    )
                }
                repeat(THEME_GRID_COLUMNS - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ThemeGridPreview() {
    ThemeGrid(
        themes = Theme.entries.toImmutableList(),
        selectedTheme = Theme.DARK_THEME,
        onThemeSelected = {},
        swatchTestTag = { it.name },
    )
}
