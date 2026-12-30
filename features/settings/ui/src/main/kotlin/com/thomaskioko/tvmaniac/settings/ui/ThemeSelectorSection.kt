package com.thomaskioko.tvmaniac.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.thomaskioko.tvmaniac.compose.components.PremiumOverlay
import com.thomaskioko.tvmaniac.compose.components.ThemeGrid
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.settings.presenter.PremiumState
import com.thomaskioko.tvmaniac.settings.presenter.ThemeModel
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ThemeSelectorSection(
    selectedTheme: ThemeModel,
    onThemeSelected: (ThemeModel) -> Unit,
    onUpgradeClick: () -> Unit,
    premium: PremiumState,
    modifier: Modifier = Modifier,
) {
    val themes = ThemeModel.sortedByDisplayOrder
    val (premiumThemes, freeThemes) = themes.map { it.theme }.partition { it.isPremium }
    val selectTheme: (Theme) -> Unit = { theme -> onThemeSelected(themes.first { it.theme == theme }) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
    ) {
        ThemeGrid(
            themes = freeThemes.toImmutableList(),
            selectedTheme = selectedTheme.theme,
            onThemeSelected = selectTheme,
            swatchTestTag = { SettingsTestTags.themeSwatch(it.name.removeSuffix("_THEME")) },
        )

        PremiumOverlay(
            locked = premium.customThemesLocked,
            badgeText = premium.badgeText,
            title = premium.themesLockedTitle,
            message = premium.themesLockedMessage,
            actionText = premium.upgradeText,
            onActionClick = onUpgradeClick,
            modifier = Modifier.testTag(SettingsTestTags.THEMES_LOCKED),
        ) {
            ThemeGrid(
                themes = premiumThemes.toImmutableList(),
                selectedTheme = selectedTheme.theme,
                onThemeSelected = selectTheme,
                swatchTestTag = { SettingsTestTags.themeSwatch(it.name.removeSuffix("_THEME")) },
            )
        }
    }
}
