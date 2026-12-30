import OnboardingUI
import TvManiac
import TvManiacKit

extension OnboardingTags {
    static var kotlin: OnboardingTags {
        let tags = OnboardingTestTags.shared
        return OnboardingTags(
            screen: tags.SCREEN_TEST_TAG,
            stepDots: tags.STEP_DOTS_TEST_TAG,
            backButton: tags.BACK_BUTTON_TEST_TAG,
            page: { page in
                switch page {
                case .welcome: tags.WELCOME_PAGE_TEST_TAG
                case .theme: tags.THEME_PAGE_TEST_TAG
                case .notifications: tags.NOTIFICATIONS_PAGE_TEST_TAG
                case .privacy: tags.PRIVACY_PAGE_TEST_TAG
                case .signIn: tags.SIGN_IN_PAGE_TEST_TAG
                }
            },
            getStartedButton: tags.GET_STARTED_BUTTON_TEST_TAG,
            skipLink: tags.SKIP_ONBOARDING_LINK_TEST_TAG,
            themeOption: { id in
                DeviceAppTheme(rawValue: id).map { tags.themeOption(name: $0.toThemeModel().theme.name) }
            },
            themeContinueButton: tags.THEME_CONTINUE_BUTTON_TEST_TAG,
            enableNotificationsButton: tags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG,
            skipNotificationsButton: tags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG,
            notificationsNextButton: tags.NOTIFICATIONS_NEXT_BUTTON_TEST_TAG,
            crashReportsSwitch: tags.CRASH_REPORTS_SWITCH_TEST_TAG,
            usageSharingSwitch: tags.USAGE_SHARING_SWITCH_TEST_TAG,
            privacyContinueButton: tags.PRIVACY_CONTINUE_BUTTON_TEST_TAG,
            privacyPolicyLink: tags.PRIVACY_POLICY_LINK_TEST_TAG,
            providerButton: { tags.providerButton(name: $0) },
            skipSignInLink: tags.SKIP_SIGN_IN_LINK_TEST_TAG,
            signInNextButton: tags.SIGN_IN_NEXT_BUTTON_TEST_TAG
        )
    }
}
