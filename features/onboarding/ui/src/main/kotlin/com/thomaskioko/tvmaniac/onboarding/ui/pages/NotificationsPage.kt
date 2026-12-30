package com.thomaskioko.tvmaniac.onboarding.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.notification_rationale_enable
import com.thomaskioko.tvmaniac.i18n.notification_rationale_message
import com.thomaskioko.tvmaniac.i18n.notification_rationale_not_now
import com.thomaskioko.tvmaniac.i18n.notification_rationale_title
import com.thomaskioko.tvmaniac.i18n.onboarding_notifications_first_message
import com.thomaskioko.tvmaniac.i18n.onboarding_notifications_first_show
import com.thomaskioko.tvmaniac.i18n.onboarding_notifications_footer
import com.thomaskioko.tvmaniac.i18n.onboarding_notifications_second_message
import com.thomaskioko.tvmaniac.i18n.onboarding_notifications_second_show
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAction
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingBackClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingEnableNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSkipNotificationsClicked
import com.thomaskioko.tvmaniac.onboarding.ui.components.AppLogoTile
import com.thomaskioko.tvmaniac.onboarding.ui.components.BackButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.ButtonFooter
import com.thomaskioko.tvmaniac.onboarding.ui.components.LinkButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.MainButton
import com.thomaskioko.tvmaniac.onboarding.ui.components.NextBar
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
        aboveBottomBar = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MainButton(
                    text = stringResource(MR.strings.notification_rationale_enable),
                    onClick = { onAction(OnboardingEnableNotificationsClicked) },
                    modifier = Modifier.testTag(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG),
                    enabled = !isRequestingPermission,
                )
                LinkButton(
                    text = stringResource(MR.strings.notification_rationale_not_now),
                    onClick = { onAction(OnboardingSkipNotificationsClicked) },
                    modifier = Modifier.testTag(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG),
                    enabled = !isRequestingPermission,
                )
                ButtonFooter(text = stringResource(MR.strings.onboarding_notifications_footer))
            }
        },
        bottomBar = {
            NextBar(
                onNextClick = { onAction(OnboardingSkipNotificationsClicked) },
                nextTestTag = OnboardingTestTags.NOTIFICATIONS_NEXT_BUTTON_TEST_TAG,
                enabled = !isRequestingPermission,
            ) {
                BackButton(onClick = { onAction(OnboardingBackClicked) }, enabled = !isRequestingPermission)
            }
        },
    ) {
        PageHeader(
            icon = Icons.Filled.Notifications,
            title = stringResource(MR.strings.notification_rationale_title),
            description = stringResource(MR.strings.notification_rationale_message),
        )
        Spacer(modifier = Modifier.height(TvManiacSpacing.large))
        Column(verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall)) {
            SampleNotification(
                show = stringResource(MR.strings.onboarding_notifications_first_show),
                message = stringResource(MR.strings.onboarding_notifications_first_message),
            )
            SampleNotification(
                show = stringResource(MR.strings.onboarding_notifications_second_show),
                message = stringResource(MR.strings.onboarding_notifications_second_message),
            )
        }
    }
}

@Composable
private fun SampleNotification(show: String, message: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TvManiacSpacing.medium, vertical = TvManiacSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLogoTile(size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = show,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun NotificationsPagePreview() {
    NotificationsPage(isRequestingPermission = false, onAction = {})
}
