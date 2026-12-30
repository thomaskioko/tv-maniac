package com.thomaskioko.tvmaniac.onboarding.ui.pages

import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.core.net.toUri
import com.thomaskioko.tvmaniac.compose.components.SwitchRow
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.btn_onboarding_continue
import com.thomaskioko.tvmaniac.i18n.label_onboarding_crash_reports
import com.thomaskioko.tvmaniac.i18n.label_onboarding_usage_sharing
import com.thomaskioko.tvmaniac.i18n.label_settings_privacy_policy
import com.thomaskioko.tvmaniac.i18n.onboarding_crash_reports_description
import com.thomaskioko.tvmaniac.i18n.onboarding_privacy_description
import com.thomaskioko.tvmaniac.i18n.onboarding_privacy_footer
import com.thomaskioko.tvmaniac.i18n.onboarding_privacy_title
import com.thomaskioko.tvmaniac.i18n.onboarding_usage_sharing_description
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingCrashReportsToggled
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPrivacyContinueClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingState
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingUsageSharingToggled
import com.thomaskioko.tvmaniac.onboarding.ui.components.MainButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.onboarding.ui.privacyState
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun PrivacyPage(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.PRIVACY_PAGE_TEST_TAG),
        mainButton = {
            MainButton(
                text = stringResource(MR.strings.btn_onboarding_continue),
                onClick = { onAction(OnboardingPrivacyContinueClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.PRIVACY_CONTINUE_BUTTON_TEST_TAG),
            )
        },
        belowMainButton = {
            TextButton(
                onClick = { openInCustomTab(context, state.privacyPolicyUrl) },
                modifier = Modifier.testTag(OnboardingTestTags.PRIVACY_POLICY_LINK_TEST_TAG),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = stringResource(MR.strings.label_settings_privacy_policy))
            }
            Text(
                text = stringResource(MR.strings.onboarding_privacy_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        PageHeader(
            icon = Icons.Filled.Favorite,
            title = stringResource(MR.strings.onboarding_privacy_title),
            description = stringResource(MR.strings.onboarding_privacy_description),
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.large))
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
        ) {
            Column {
                SwitchRow(
                    icon = Icons.Filled.BugReport,
                    title = stringResource(MR.strings.label_onboarding_crash_reports),
                    description = stringResource(MR.strings.onboarding_crash_reports_description),
                    checked = state.crashReportsEnabled,
                    onCheckedChange = { onAction(OnboardingCrashReportsToggled(it)) },
                    modifier = Modifier.testTag(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG),
                )
                if (state.showUsageSharing) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    SwitchRow(
                        icon = Icons.Filled.BarChart,
                        title = stringResource(MR.strings.label_onboarding_usage_sharing),
                        description = stringResource(MR.strings.onboarding_usage_sharing_description),
                        checked = state.usageSharingEnabled,
                        onCheckedChange = { onAction(OnboardingUsageSharingToggled(it)) },
                        modifier = Modifier.testTag(OnboardingTestTags.USAGE_SHARING_SWITCH_TEST_TAG),
                    )
                }
            }
        }
    }
}

private fun openInCustomTab(context: Context, url: String) {
    CustomTabsIntent.Builder().build().launchUrl(context, url.toUri())
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun PrivacyPagePreview() {
    PrivacyPage(state = privacyState, onAction = {})
}
