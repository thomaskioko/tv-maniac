package com.thomaskioko.tvmaniac.testtags.onboarding

public object OnboardingTestTags {
    public const val SCREEN_TEST_TAG: String = "onboarding_screen"
    public const val STEP_DOTS_TEST_TAG: String = "onboarding_step_dots"
    public const val BACK_BUTTON_TEST_TAG: String = "onboarding_back_button"

    public const val WELCOME_PAGE_TEST_TAG: String = "onboarding_welcome_page"
    public const val GET_STARTED_BUTTON_TEST_TAG: String = "onboarding_get_started_button"
    public const val SKIP_ONBOARDING_LINK_TEST_TAG: String = "onboarding_skip_link"

    public const val THEME_PAGE_TEST_TAG: String = "onboarding_theme_page"
    public const val THEME_CONTINUE_BUTTON_TEST_TAG: String = "onboarding_theme_continue_button"

    public const val NOTIFICATIONS_PAGE_TEST_TAG: String = "onboarding_notifications_page"
    public const val ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG: String = "onboarding_enable_notifications_button"
    public const val SKIP_NOTIFICATIONS_BUTTON_TEST_TAG: String = "onboarding_skip_notifications_button"
    public const val NOTIFICATIONS_NEXT_BUTTON_TEST_TAG: String = "onboarding_notifications_next_button"

    public const val PRIVACY_PAGE_TEST_TAG: String = "onboarding_privacy_page"
    public const val CRASH_REPORTS_SWITCH_TEST_TAG: String = "onboarding_crash_reports_switch"
    public const val USAGE_SHARING_SWITCH_TEST_TAG: String = "onboarding_usage_sharing_switch"
    public const val PRIVACY_CONTINUE_BUTTON_TEST_TAG: String = "onboarding_privacy_continue_button"
    public const val PRIVACY_POLICY_LINK_TEST_TAG: String = "onboarding_privacy_policy_link"

    public const val SIGN_IN_PAGE_TEST_TAG: String = "onboarding_sign_in_page"
    public const val SKIP_SIGN_IN_LINK_TEST_TAG: String = "onboarding_skip_sign_in_link"
    public const val SIGN_IN_NEXT_BUTTON_TEST_TAG: String = "onboarding_sign_in_next_button"

    public fun themeOption(name: String): String = "onboarding_theme_option_${name.lowercase()}"
    public fun providerButton(name: String): String = "onboarding_provider_button_${name.lowercase()}"
}
