package com.thomaskioko.tvmaniac.onboarding.ui.roborazzi

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.thomaskioko.tvmaniac.compose.components.TvManiacBackground
import com.thomaskioko.tvmaniac.compose.util.LocalAutoAdvanceEnabled
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingState
import com.thomaskioko.tvmaniac.onboarding.ui.OnboardingScreen
import com.thomaskioko.tvmaniac.onboarding.ui.lockedThemeState
import com.thomaskioko.tvmaniac.onboarding.ui.notificationsState
import com.thomaskioko.tvmaniac.onboarding.ui.privacyState
import com.thomaskioko.tvmaniac.onboarding.ui.requestingPermissionState
import com.thomaskioko.tvmaniac.onboarding.ui.signInErrorState
import com.thomaskioko.tvmaniac.onboarding.ui.signInState
import com.thomaskioko.tvmaniac.onboarding.ui.signInWithPostersState
import com.thomaskioko.tvmaniac.onboarding.ui.signingInState
import com.thomaskioko.tvmaniac.onboarding.ui.themeState
import com.thomaskioko.tvmaniac.onboarding.ui.traktOnlyState
import com.thomaskioko.tvmaniac.onboarding.ui.welcomeState
import com.thomaskioko.tvmaniac.onboarding.ui.welcomeWithPostersState
import com.thomaskioko.tvmaniac.screenshottests.captureMultiDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class OnboardingScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboardingWelcomePage() = capture("OnboardingWelcomePage", welcomeState)

    @Test
    fun onboardingWelcomePageWithPosters() = capture("OnboardingWelcomePageWithPosters", welcomeWithPostersState)

    @Test
    fun onboardingSignInPageWithPosters() = capture("OnboardingSignInPageWithPosters", signInWithPostersState)

    @Test
    fun onboardingThemePage() = capture("OnboardingThemePage", themeState)

    @Test
    fun onboardingThemePageLocked() = capture("OnboardingThemePageLocked", lockedThemeState)

    @Test
    fun onboardingNotificationsPage() = capture("OnboardingNotificationsPage", notificationsState)

    @Test
    fun onboardingNotificationsPageRequestingPermission() =
        capture("OnboardingNotificationsPageRequestingPermission", requestingPermissionState)

    @Test
    fun onboardingPrivacyPage() = capture("OnboardingPrivacyPage", privacyState)

    @Test
    fun onboardingPrivacyPageLargeFont() = capture("OnboardingPrivacyPageLargeFont", privacyState, fontScale = 2f)

    @Test
    fun onboardingSignInPageBothProviders() = capture("OnboardingSignInPageBothProviders", signInState)

    @Test
    fun onboardingSignInPageTraktOnly() = capture("OnboardingSignInPageTraktOnly", traktOnlyState)

    @Test
    fun onboardingSignInPageSigningIn() = capture("OnboardingSignInPageSigningIn", signingInState)

    @Test
    fun onboardingSignInPageError() = capture("OnboardingSignInPageError", signInErrorState)

    private fun capture(name: String, state: OnboardingState, fontScale: Float = 1f) {
        composeTestRule.captureMultiDevice(name) {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalAutoAdvanceEnabled provides false,
            ) {
                TvManiacBackground {
                    OnboardingScreen(state = state, onAction = {})
                }
            }
        }
    }
}
