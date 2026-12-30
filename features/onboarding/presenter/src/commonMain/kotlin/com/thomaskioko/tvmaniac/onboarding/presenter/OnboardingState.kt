package com.thomaskioko.tvmaniac.onboarding.presenter

import com.thomaskioko.tvmaniac.core.view.UiMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

public data class OnboardingState(
    val pages: ImmutableList<OnboardingPage> = persistentListOf(OnboardingPage.WELCOME),
    val currentPage: OnboardingPage = OnboardingPage.WELCOME,
    val theme: OnboardingTheme? = OnboardingTheme.SYSTEM,
    val crashReportsEnabled: Boolean = true,
    val showUsageSharing: Boolean = false,
    val usageSharingEnabled: Boolean = false,
    val privacyPolicyUrl: String = "",
    val isRequestingPermission: Boolean = false,
    val providers: ImmutableList<OnboardingAuthProvider> = persistentListOf(),
    val signingInProvider: OnboardingSyncProvider? = null,
    val message: UiMessage? = null,
)

public enum class OnboardingPage { WELCOME, THEME, NOTIFICATIONS, PRIVACY, SIGN_IN }

public enum class OnboardingTheme { SYSTEM, LIGHT, DARK }

public data class OnboardingAuthProvider(val provider: OnboardingSyncProvider, val label: String)

public enum class OnboardingSyncProvider { TRAKT, SIMKL }
