package com.thomaskioko.tvmaniac.onboarding.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingAuthProvider
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPage
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingPoster
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingState
import com.thomaskioko.tvmaniac.onboarding.presenter.OnboardingSyncProvider
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal class OnboardingPreviewParameterProvider : PreviewParameterProvider<OnboardingState> {
    override val values: Sequence<OnboardingState>
        get() = sequenceOf(
            welcomeState,
            welcomeWithPostersState,
            themeState,
            lockedThemeState,
            notificationsState,
            requestingPermissionState,
            privacyState,
            signInState,
            signInWithPostersState,
            traktOnlyState,
            signingInState,
            signInErrorState,
        )
}

internal val traktProvider = OnboardingAuthProvider(OnboardingSyncProvider.TRAKT, "Continue with Trakt")
internal val simklProvider = OnboardingAuthProvider(OnboardingSyncProvider.SIMKL, "Continue with Simkl")

internal val welcomeState = OnboardingState(
    pages = OnboardingPage.entries.toImmutableList(),
    providers = persistentListOf(traktProvider, simklProvider),
)

internal val welcomeWithPostersState = welcomeState.copy(
    posters = List(24) { OnboardingPoster(showId = it.toLong(), posterUrl = "poster $it") }.toImmutableList(),
)

internal val themeState = welcomeState.copy(
    currentPage = OnboardingPage.THEME,
    themes = Theme.entries.sortedBy { it.displayOrder }.take(6).toImmutableList(),
    theme = Theme.DARK_THEME,
)

internal val lockedThemeState = welcomeState.copy(currentPage = OnboardingPage.THEME)

internal val notificationsState = welcomeState.copy(currentPage = OnboardingPage.NOTIFICATIONS)

internal val requestingPermissionState = notificationsState.copy(isRequestingPermission = true)

internal val privacyState = welcomeState.copy(currentPage = OnboardingPage.PRIVACY)

internal val signInState = welcomeState.copy(currentPage = OnboardingPage.SIGN_IN)

internal val signInWithPostersState = welcomeWithPostersState.copy(currentPage = OnboardingPage.SIGN_IN)

internal val traktOnlyState = signInState.copy(providers = persistentListOf(traktProvider))

internal val signingInState = signInState.copy(signingInProvider = OnboardingSyncProvider.TRAKT)

internal val signInErrorState = signInState.copy(message = UiMessage("Sign-in failed. Please try again."))
