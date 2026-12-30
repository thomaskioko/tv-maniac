package com.thomaskioko.tvmaniac.app.test.compose.flows.onboarding

import android.Manifest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.test.platform.app.InstrumentationRegistry
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.app.test.BaseAppFlowTest
import com.thomaskioko.tvmaniac.app.test.compose.stubs.TEST_SIMKL_ACCOUNT_ID
import com.thomaskioko.tvmaniac.app.test.compose.stubs.stubRecorded
import com.thomaskioko.tvmaniac.testing.integration.Endpoints
import com.thomaskioko.tvmaniac.testing.integration.MockEngineHandler
import com.thomaskioko.tvmaniac.testing.integration.ui.SystemDialog
import com.thomaskioko.tvmaniac.testing.integration.ui.dismissSystemDialog
import com.thomaskioko.tvmaniac.testing.integration.ui.isRobolectricRuntime
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

@OptIn(ExperimentalTestApi::class)
internal class OnboardingFlowTest : BaseAppFlowTest() {

    @Test
    fun givenSignedOutUser_whenPagesAreSkipped_thenDiscoverOpensNowAndOnNextLaunch() =
        runAppFlowTest(onboardingCompleted = false) {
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
    fun givenNewInstall_whenWelcomeOpens_thenOnboardingSendsNoPosterRequestOfItsOwn() {
        val sentRequests = CopyOnWriteArrayList<String>()
        val requestsOfDiscover = listOf("GET /shows/popular", "GET /shows/trending", "GET /shows/trending")

        runAppFlowTest(
            onboardingCompleted = false,
            beforeLaunch = {
                MockEngineHandler.handler.stubRecorded(Endpoints.PublicCatalog.ShowsTrending, sentRequests)
                MockEngineHandler.handler.stubRecorded(Endpoints.PublicCatalog.ShowsPopular, sentRequests)
            },
        ) {
            composeUi.waitUntil(timeoutMillis = 15_000L) { sentRequests.size >= requestsOfDiscover.size }
            composeUi.waitForIdle()

            onboardingRobot.assertWelcomePageDisplayed()
            sentRequests.sorted() shouldBe requestsOfDiscover
        }
    }

    @Test
    fun givenWelcomePage_whenSkipped_thenDiscoverOpensNowAndOnNextLaunch() = runAppFlowTest(onboardingCompleted = false) {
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
    fun givenOpenPage_whenBackIsPressed_thenPreviousPageOpens() = runAppFlowTest(onboardingCompleted = false) {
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
        runAppFlowTest(onboardingCompleted = false) {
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
        scenarios.settings.resetOnboarding()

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
    fun givenSignInPage_whenTraktSignInSucceeds_thenDiscoverOpens() = runAppFlowTest(onboardingCompleted = false) {
        scenarios.stubAuthenticatedSyncOnSignIn()

        onboardingRobot
            .goToSignInPage()
            .clickProvider("TRAKT")

        discoverRobot.assertDiscoverScreenDisplayed()
        onboardingRobot.assertOnboardingDoesNotExist()
    }

    @Test
    fun givenSignInPage_whenSimklSignInSucceeds_thenDiscoverOpensAndProfileShowsSimklUser() =
        runAppFlowTest(onboardingCompleted = false) {
            scenarios.stubUnauthenticatedState()
            scenarios.stubOnSignIn(SyncProviderSource.SIMKL)

            onboardingRobot
                .goToSignInPage()
                .clickProvider("SIMKL")

            discoverRobot.assertDiscoverScreenDisplayed()
            onboardingRobot.assertOnboardingDoesNotExist()
            homeRobot.clickProfileTab()
            profileRobot.assertUserCardDisplayed(slug = TEST_SIMKL_ACCOUNT_ID.toString())
        }

    private fun grantNotificationPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }
}
