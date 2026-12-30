package com.thomaskioko.tvmaniac.onboarding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.settings_theme_dark
import com.thomaskioko.tvmaniac.i18n.settings_theme_light
import com.thomaskioko.tvmaniac.i18n.settings_theme_system
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingTheme
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun ThemeSelector(
    selectedTheme: OnboardingTheme?,
    onThemeSelected: (OnboardingTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier
                .selectableGroup()
                .height(IntrinsicSize.Min)
                .padding(TvManiacSpacing.xxSmall),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
        ) {
            OnboardingTheme.entries.forEach { theme ->
                ThemeOption(
                    label = theme.label(),
                    icon = theme.icon,
                    selected = theme == selectedTheme,
                    onClick = { onThemeSelected(theme) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(OnboardingTestTags.themeOption(theme.name)),
                )
            }
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = TvManiacSpacing.small, horizontal = TvManiacSpacing.xxSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xxSmall),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = contentColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingTheme.label(): String = when (this) {
    OnboardingTheme.SYSTEM -> stringResource(MR.strings.settings_theme_system)
    OnboardingTheme.LIGHT -> stringResource(MR.strings.settings_theme_light)
    OnboardingTheme.DARK -> stringResource(MR.strings.settings_theme_dark)
}

private val OnboardingTheme.icon: ImageVector
    get() = when (this) {
        OnboardingTheme.SYSTEM -> Icons.Outlined.Smartphone
        OnboardingTheme.LIGHT -> Icons.Outlined.LightMode
        OnboardingTheme.DARK -> Icons.Outlined.DarkMode
    }

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ThemeSelectorPreview() {
    ThemeSelector(selectedTheme = OnboardingTheme.SYSTEM, onThemeSelected = {})
}
