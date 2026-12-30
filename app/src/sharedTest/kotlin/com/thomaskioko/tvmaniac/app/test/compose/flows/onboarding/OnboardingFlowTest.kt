package com.thomaskioko.tvmaniac.app.test.compose.flows.onboarding

import android.Manifest
import androidx.test.platform.app.InstrumentationRegistry
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.app.test.TestAppComponent
import com.thomaskioko.tvmaniac.app.test.compose.stubs.ONBOARDING_FLAG_KEY
import com.thomaskioko.tvmaniac.testing.integration.ui.SystemDialog
import com.thomaskioko.tvmaniac.testing.integration.ui.dismissSystemDialog
import com.thomaskioko.tvmaniac.testing.integration.ui.isRobolectricRuntime
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import org.junit.Test

internal class OnboardingFlowTest : BaseAppFlowTest() {

    private val enableOnboarding: TestAppComponent.() -> Unit = {
        featureFlagsRemoteConfig.setBoolean(ONBOARDING_FLAG_KEY, true)
    }

    @Test
    fun givenSignedOutUser_whenPagesAreSkipped_thenDiscoverOpensNowAndOnNextLaunch() =
        runAppFlowTest(beforeLaunch = enableOnboarding) {
            onboardingRobot
                .assertOnboardingDisplayed()
                .assertDoesNotExist(DiscoverTestTags.SCREEN_TEST_TAG)
                .assertDoesNotExist(HomeTestTags.NAVIGATION_BAR)
                .assertWelcomePageDisplayed()
                .clickGetStarted()
                .assertThemePageDisplayed()
                .selectTheme("AQUA_THEME")
                .clickThemeContinue()
                .assertNotificationsPageDisplayed()
                .clickSkipNotifications()
                .assertPrivacyPageDisplayed()
                .toggleCrashReportsOff()
                .clickPrivacyContinue()
                .assertSignInPageDisplayed()
                .assertDoesNotExist(DiscoverTestTags.SCREEN_TEST_TAG)
                .clickContinueWithoutAccount()

            discoverRobot.assertDiscoverScreenDisplayed()
            onboardingRobot.assertOnboardingDoesNotExist()

            relaunchApp()

            discoverRobot.assertDiscoverScreenDisplayed()
            onboardingRobot.assertOnboardingDoesNotExist()
        }

    @Test
    fun givenWelcomePage_whenSkipped_thenDiscoverOpensNowAndOnNextLaunch() = runAppFlowTest(beforeLaunch = enableOnboarding) {
        onboardingRobot
            .assertWelcomePageDisplayed()
            .clickSkip()

        discoverRobot.assertDiscoverScreenDisplayed()
        onboardingRobot.assertOnboardingDoesNotExist()

        relaunchApp()

        discoverRobot.assertDiscoverScreenDisplayed()
        onboardingRobot.assertOnboardingDoesNotExist()
    }

    @Test
    fun givenOpenPage_whenBackIsPressed_thenPreviousPageOpens() = runAppFlowTest(beforeLaunch = enableOnboarding) {
        onboardingRobot
            .clickGetStarted()
            .clickThemeContinue()
            .assertNotificationsPageDisplayed()
            .pressBack()
            .assertThemePageDisplayed()
            .pressBack()
            .assertWelcomePageDisplayed()
    }

    @Test
    fun givenNotificationsPage_whenPermissionIsAnswered_thenPrivacyPageOpens() =
        runAppFlowTest(beforeLaunch = enableOnboarding) {
            if (isRobolectricRuntime) grantNotificationPermission()

            onboardingRobot
                .clickGetStarted()
                .clickThemeContinue()
                .clickEnableNotifications()

            dismissSystemDialog(SystemDialog.NotificationPermissionDeny)

            onboardingRobot.assertPrivacyPageDisplayed()
        }

    @Test
    fun givenSignedInUser_whenOnboardingEnds_thenDiscoverOpensWithNoSignInPage() = runAppFlowTest {
        scenarios.stubAuthenticatedSync()
        rootRobot.dismissNotificationRationale()
        discoverRobot.assertDiscoverScreenDisplayed()
        scenarios.flags.enableOnboarding()

        relaunchApp()

        onboardingRobot
            .assertWelcomePageDisplayed()
            .clickGetStarted()
            .clickThemeContinue()
            .clickSkipNotifications()
            .assertPrivacyPageDisplayed()
            .clickPrivacyContinue()

        discoverRobot.assertDiscoverScreenDisplayed()
        onboardingRobot.assertOnboardingDoesNotExist()
    }

    @Test
    fun givenSignInPage_whenTraktSignInSucceeds_thenDiscoverOpens() = runAppFlowTest(beforeLaunch = enableOnboarding) {
        scenarios.stubAuthenticatedSyncOnSignIn()

        onboardingRobot
            .goToSignInPage()
            .clickProvider("TRAKT")

        discoverRobot.assertDiscoverScreenDisplayed()
        onboardingRobot.assertOnboardingDoesNotExist()
    }

    private fun grantNotificationPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }
}
