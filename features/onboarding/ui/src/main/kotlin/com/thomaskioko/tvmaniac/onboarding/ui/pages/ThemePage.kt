package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.btn_onboarding_continue
import com.thomaskioko.tvmaniac.i18n.onboarding_theme_description
import com.thomaskioko.tvmaniac.i18n.onboarding_theme_title
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingTheme
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeContinueClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingThemeSelected
import com.thomaskioko.tvmaniac.onboarding.ui.components.MainButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.onboarding.ui.components.ThemeSelector
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun ThemePage(
    theme: OnboardingTheme?,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.THEME_PAGE_TEST_TAG),
        mainButton = {
            MainButton(
                text = stringResource(MR.strings.btn_onboarding_continue),
                onClick = { onAction(OnboardingThemeContinueClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG),
            )
        },
    ) {
        PageHeader(
            title = stringResource(MR.strings.onboarding_theme_title),
            description = stringResource(MR.strings.onboarding_theme_description),
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.large))
        ThemeSelector(
            selectedTheme = theme,
            onThemeSelected = { onAction(OnboardingThemeSelected(it)) },
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ThemePagePreview() {
    ThemePage(theme = OnboardingTheme.DARK, onAction = {})
}
