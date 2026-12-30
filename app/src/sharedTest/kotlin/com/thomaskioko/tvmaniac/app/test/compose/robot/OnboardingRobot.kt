package com.thomaskioko.tvmaniac.app.test.compose.robot

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.thomaskioko.tvmaniac.testing.integration.ui.BaseRobot
import com.thomaskioko.tvmaniac.testtags.onboarding.OnboardingTestTags

@OptIn(ExperimentalTestApi::class)
internal class OnboardingRobot(composeUi: ComposeUiTest) : BaseRobot<OnboardingRobot>(composeUi) {

    fun assertOnboardingDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.SCREEN_TEST_TAG)
    }

    fun assertOnboardingDoesNotExist() = apply {
        assertDoesNotExist(OnboardingTestTags.SCREEN_TEST_TAG)
    }

    fun assertWelcomePageDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.WELCOME_PAGE_TEST_TAG)
    }

    fun clickGetStarted() = apply {
        click(OnboardingTestTags.GET_STARTED_BUTTON_TEST_TAG)
    }

    fun clickSkip() = apply {
        click(OnboardingTestTags.SKIP_ONBOARDING_LINK_TEST_TAG)
    }

    fun assertThemePageDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.THEME_PAGE_TEST_TAG)
    }

    fun selectTheme(name: String) = apply {
        click(OnboardingTestTags.themeOption(name))
        assertSelected(OnboardingTestTags.themeOption(name))
    }

    fun clickThemeContinue() = apply {
        click(OnboardingTestTags.THEME_CONTINUE_BUTTON_TEST_TAG)
    }

    fun assertNotificationsPageDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.NOTIFICATIONS_PAGE_TEST_TAG)
    }

    fun clickEnableNotifications() = apply {
        click(OnboardingTestTags.ENABLE_NOTIFICATIONS_BUTTON_TEST_TAG)
    }

    fun clickSkipNotifications() = apply {
        click(OnboardingTestTags.SKIP_NOTIFICATIONS_BUTTON_TEST_TAG)
    }

    fun assertPrivacyPageDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.PRIVACY_PAGE_TEST_TAG)
    }

    fun toggleCrashReportsOff() = apply {
        assertChecked(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)
        click(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)
        assertUnchecked(OnboardingTestTags.CRASH_REPORTS_SWITCH_TEST_TAG)
    }

    fun clickPrivacyContinue() = apply {
        click(OnboardingTestTags.PRIVACY_CONTINUE_BUTTON_TEST_TAG)
    }

    fun assertSignInPageDisplayed() = apply {
        assertDisplayed(OnboardingTestTags.SIGN_IN_PAGE_TEST_TAG)
    }

    fun clickProvider(name: String) = apply {
        click(OnboardingTestTags.providerButton(name))
    }

    fun clickContinueWithoutAccount() = apply {
        click(OnboardingTestTags.SKIP_SIGN_IN_LINK_TEST_TAG)
    }

    fun goToSignInPage() = apply {
        clickGetStarted()
        clickThemeContinue()
        clickSkipNotifications()
        clickPrivacyContinue()
        assertSignInPageDisplayed()
    }
}
