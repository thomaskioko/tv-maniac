package com.thomaskioko.tvmaniac.onboarding.presenter

import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

public data class OnboardingState(
    val pages: ImmutableList<OnboardingPage> = persistentListOf(OnboardingPage.WELCOME),
    val currentPage: OnboardingPage = OnboardingPage.WELCOME,
    val posters: ImmutableList<OnboardingPoster> = persistentListOf(),
    val themes: ImmutableList<Theme> = availableThemes(hasCustomThemes = false),
    val theme: Theme = Theme.SYSTEM_THEME,
    val crashReportsEnabled: Boolean = true,
    val showUsageSharing: Boolean = false,
    val usageSharingEnabled: Boolean = false,
    val privacyPolicyUrl: String = "",
    val isRequestingPermission: Boolean = false,
    val providers: ImmutableList<OnboardingAuthProvider> = persistentListOf(),
    val signingInProvider: OnboardingSyncProvider? = null,
    val message: UiMessage? = null,
)

public data class OnboardingPoster(val showId: Long, val posterUrl: String)

public enum class OnboardingPage { WELCOME, THEME, NOTIFICATIONS, PRIVACY, SIGN_IN }

public data class OnboardingAuthProvider(val provider: OnboardingSyncProvider, val label: String)

public enum class OnboardingSyncProvider { TRAKT, SIMKL }

private const val MAX_THEMES = 6

internal fun availableThemes(hasCustomThemes: Boolean): ImmutableList<Theme> = Theme.entries
    .filter { theme -> hasCustomThemes || !theme.isPremium }
    .sortedBy { theme -> theme.displayOrder }
    .take(MAX_THEMES)
    .toImmutableList()
