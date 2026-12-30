package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.android.designsystem.R
import com.thomaskioko.tvmaniac.compose.components.ProviderButton
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.label_onboarding_continue_without_account
import com.thomaskioko.tvmaniac.i18n.label_settings_account_sync_description
import com.thomaskioko.tvmaniac.i18n.onboarding_sign_in_title
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAuthProvider
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingBackClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingProviderClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipSignInClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSyncProvider
import com.thomaskioko.tvmaniac.onboarding.ui.components.BackButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.LinkButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.NextBar
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.onboarding.ui.signingInState
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun SignInPage(
    providers: ImmutableList<OnboardingAuthProvider>,
    signingInProvider: OnboardingSyncProvider?,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSigningIn = signingInProvider != null

    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.SIGN_IN_PAGE_TEST_TAG),
        isContentAboveButtons = true,
        aboveBottomBar = {
            providers.forEach { option ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    ProviderButton(
                        text = option.label,
                        logo = option.provider.logo,
                        onClick = { onAction(OnboardingProviderClicked(option.provider)) },
                        modifier = Modifier.testTag(OnboardingTestTags.providerButton(option.provider.name)),
                        enabled = !isSigningIn,
                    )
                    if (option.provider == signingInProvider) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = TvManiacSpacing.large)
                                .size(20.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            strokeWidth = 2.dp,
                            trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f),
                        )
                    }
                }
            }
            LinkButton(
                text = stringResource(MR.strings.label_onboarding_continue_without_account),
                onClick = { onAction(OnboardingSkipSignInClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.SKIP_SIGN_IN_LINK_TEST_TAG),
                enabled = !isSigningIn,
            )
        },
        bottomBar = {
            NextBar(
                onNextClick = { onAction(OnboardingSkipSignInClicked) },
                nextTestTag = OnboardingTestTags.SIGN_IN_NEXT_BUTTON_TEST_TAG,
                enabled = !isSigningIn,
            ) {
                BackButton(onClick = { onAction(OnboardingBackClicked) }, enabled = !isSigningIn)
            }
        },
    ) {
        PageHeader(
            icon = Icons.Filled.Person,
            title = stringResource(MR.strings.onboarding_sign_in_title),
            description = stringResource(MR.strings.label_settings_account_sync_description),
        )
    }
}

@get:DrawableRes
private val OnboardingSyncProvider.logo: Int
    get() = when (this) {
        OnboardingSyncProvider.TRAKT -> R.drawable.ic_trakt_mono
        OnboardingSyncProvider.SIMKL -> R.drawable.ic_simkl_mono
    }

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SignInPagePreview() {
    SignInPage(
        providers = signingInState.providers,
        signingInProvider = signingInState.signingInProvider,
        onAction = {},
    )
}
