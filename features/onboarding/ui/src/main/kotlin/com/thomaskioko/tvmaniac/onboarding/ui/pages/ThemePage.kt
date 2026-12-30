package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemeGrid
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.onboarding_theme_description
import com.thomaskioko.tvmaniac.i18n.onboarding_theme_footer
import com.thomaskioko.tvmaniac.i18n.onboarding_theme_title
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingBackClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeContinueClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeSelected
import com.thomaskioko.tvmaniac.onboarding.ui.components.BackButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.NextBar
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.onboarding.ui.themeState
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun ThemePage(
    themes: ImmutableList<Theme>,
    theme: Theme,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.THEME_PAGE_TEST_TAG),
        bottomBar = {
            NextBar(
                onNextClick = { onAction(OnboardingThemeContinueClicked) },
                nextTestTag = OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG,
            ) {
                BackButton(onClick = { onAction(OnboardingBackClicked) })
            }
        },
    ) {
        PageHeader(
            icon = Icons.Filled.Palette,
            title = stringResource(MR.strings.onboarding_theme_title),
            description = stringResource(MR.strings.onboarding_theme_description),
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.large))
        ThemeGrid(
            themes = themes,
            selectedTheme = theme,
            onThemeSelected = { onAction(OnboardingThemeSelected(it)) },
            swatchTestTag = { OnboardingTestTags.themeOption(it.name) },
            modifier = Modifier.selectableGroup(),
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = TvManiacSpacing.medium),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        )
        Text(
            text = stringResource(MR.strings.onboarding_theme_footer),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ThemePagePreview() {
    ThemePage(themes = themeState.themes, theme = themeState.theme, onAction = {})
}
