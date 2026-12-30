package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.notification_rationale_enable
import com.thomaskioko.tvmaniac.i18n.notification_rationale_message
import com.thomaskioko.tvmaniac.i18n.notification_rationale_not_now
import com.thomaskioko.tvmaniac.i18n.notification_rationale_title
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingEnableNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.ui.components.MainButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageHeader
import com.thomaskioko.tvmaniac.onboarding.ui.components.PageLayout
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun NotificationsPage(
    isRequestingPermission: Boolean,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PageLayout(
        modifier = modifier.testTag(OnboardingTestTags.NOTIFICATIONS_PAGE_TEST_TAG),
        mainButton = {
            MainButton(
                text = stringResource(MR.strings.notification_rationale_enable),
                onClick = { onAction(OnboardingEnableNotificationsClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG),
                enabled = !isRequestingPermission,
            )
        },
        belowMainButton = {
            TextButton(
                onClick = { onAction(OnboardingSkipNotificationsClicked) },
                modifier = Modifier.testTag(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG),
                enabled = !isRequestingPermission,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = stringResource(MR.strings.notification_rationale_not_now))
            }
        },
    ) {
        PageHeader(
            icon = Icons.Outlined.NotificationsActive,
            title = stringResource(MR.strings.notification_rationale_title),
            description = stringResource(MR.strings.notification_rationale_message),
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun NotificationsPagePreview() {
    NotificationsPage(isRequestingPermission = false, onAction = {})
}
