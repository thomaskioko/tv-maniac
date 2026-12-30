package com.thomaskioko.tvmaniac.onboarding.ui.pages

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
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.btn_onboarding_skip
import com.thomaskioko.tvmaniac.i18n.onboarding_description
import com.thomaskioko.tvmaniac.i18n.onboarding_headline
import com.thomaskioko.tvmaniac.i18n.settings_about_app_name
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingGetStartedClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipClicked
import com.thomaskioko.tvmaniac.onboarding.ui.components.LinkButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.NextBar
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
        isContentAboveButtons = true,
        bottomBar = {
            NextBar(
                onNextClick = { onAction(OnboardingGetStartedClicked) },
                nextTestTag = OnboardingTestTags.GET_STARTED_BUTTON_TEST_TAG,
            ) {
                LinkButton(
                    text = stringResource(MR.strings.btn_onboarding_skip),
                    onClick = { onAction(OnboardingSkipClicked) },
                    modifier = Modifier.testTag(OnboardingTestTags.SKIP_ONBOARDING_LINK_TEST_TAG),
                )
            }
        },
    ) {
        PageHeader(
            title = stringResource(MR.strings.onboarding_headline),
            description = stringResource(MR.strings.onboarding_description),
        ) {
            Text(
                text = stringResource(MR.strings.settings_about_app_name),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun WelcomePagePreview() {
    WelcomePage(onAction = {})
}
