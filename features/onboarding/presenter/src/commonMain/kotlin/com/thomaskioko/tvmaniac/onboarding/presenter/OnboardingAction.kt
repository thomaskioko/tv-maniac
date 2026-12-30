package com.thomaskioko.tvmaniac.onboarding.presenter

import com.thomaskioko.tvmaniac.core.theme.api.Theme

public sealed interface OnboardingAction

public data object OnboardingGetStartedClicked : OnboardingAction

public data object OnboardingSkipClicked : OnboardingAction

public data object OnboardingBackClicked : OnboardingAction

public data class OnboardingThemeSelected(val theme: Theme) : OnboardingAction

public data object OnboardingThemeContinueClicked : OnboardingAction

public data class OnboardingCrashReportsToggled(val enabled: Boolean) : OnboardingAction

public data class OnboardingUsageSharingToggled(val enabled: Boolean) : OnboardingAction

public data object OnboardingPrivacyContinueClicked : OnboardingAction

public data object OnboardingEnableNotificationsClicked : OnboardingAction

public data object OnboardingSkipNotificationsClicked : OnboardingAction

public data class OnboardingProviderClicked(val provider: OnboardingSyncProvider) : OnboardingAction

public data object OnboardingSkipSignInClicked : OnboardingAction

public data class OnboardingMessageShown(val id: Long) : OnboardingAction
