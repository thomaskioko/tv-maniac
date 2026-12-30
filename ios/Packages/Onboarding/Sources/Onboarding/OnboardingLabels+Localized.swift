import OnboardingUI
import TvManiacKit

extension OnboardingLabels {
    static var localized: OnboardingLabels {
        OnboardingLabels(
            appName: String(.settings_about_app_name),
            headline: String(.onboarding_headline),
            description: String(.onboarding_description),
            next: String(.cd_onboarding_next),
            skip: String(.btn_onboarding_skip),
            back: String(.cd_back),
            themeTitle: String(.onboarding_theme_title),
            themeDescription: String(.onboarding_theme_description),
            themeFooter: String(.onboarding_theme_footer),
            notificationsTitle: String(.notification_rationale_title),
            notificationsDescription: String(.notification_rationale_message),
            sampleNotifications: [
                OnboardingSampleNotification(
                    show: String(.onboarding_notifications_first_show),
                    message: String(.onboarding_notifications_first_message)
                ),
                OnboardingSampleNotification(
                    show: String(.onboarding_notifications_second_show),
                    message: String(.onboarding_notifications_second_message)
                ),
            ],
            notificationsFooter: String(.onboarding_notifications_footer),
            enableNotifications: String(.notification_rationale_enable),
            skipNotifications: String(.notification_rationale_not_now),
            privacyTitle: String(.onboarding_privacy_title),
            privacyDescription: String(.onboarding_privacy_description),
            crashReportsTitle: String(.label_onboarding_crash_reports),
            crashReportsDescription: String(.onboarding_crash_reports_description),
            usageSharingTitle: String(.label_onboarding_usage_sharing),
            usageSharingDescription: String(.onboarding_usage_sharing_description),
            privacyPolicy: String(.label_settings_privacy_policy),
            privacyFooter: String(.onboarding_privacy_footer),
            signInTitle: String(.onboarding_sign_in_title),
            signInDescription: String(.label_settings_account_sync_description),
            skipSignIn: String(.label_onboarding_continue_without_account),
            step: { current, count in
                String(format: String(.cd_onboarding_step), Int32(current), Int32(count))
            }
        )
    }
}
