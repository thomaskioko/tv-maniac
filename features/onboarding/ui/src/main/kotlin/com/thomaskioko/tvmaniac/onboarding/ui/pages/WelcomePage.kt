package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.btn_onboarding_get_started
import com.thomaskioko.tvmaniac.i18n.onboarding_description
import com.thomaskioko.tvmaniac.i18n.onboarding_headline
import com.thomaskioko.tvmaniac.i18n.settings_about_app_name
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingGetStartedClicked
import com.thomaskioko.tvmaniac.onboarding.ui.components.MainButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun WelcomePage(
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.WELCOME_PAGE_TEST_TAG),
        isContentCentered = false,
        mainButton = {
            MainButton(
                text = stringResource(MR.strings.btn_onboarding_get_started),
                onClick = { onAction(OnboardingGetStartedClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.GET_STARTED_BUTTON_TEST_TAG),
            )
        },
    ) {
        Text(
            text = stringResource(MR.strings.settings_about_app_name),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.xSmall))
        PageHeader(
            title = stringResource(MR.strings.onboarding_headline),
            description = stringResource(MR.strings.onboarding_description),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WelcomePagePreview() {
    WelcomePage(onAction = {})
}
