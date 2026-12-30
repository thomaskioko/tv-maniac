package com.thomaskioko.tvmaniac.onboarding.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.discover.ObservePopularShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTrendingShowsInteractor
import com.thomaskioko.tvmaniac.domain.user.PRIVACY_POLICY_URL
import com.thomaskioko.tvmaniac.domain.user.authProviderOptions
import com.thomaskioko.tvmaniac.domain.user.toUiMessage
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.SimklLoginFlagQualifier
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.onboarding.nav.scope.OnboardingScope
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@OptIn(ExperimentalCoroutinesApi::class)
@ChildPresenter(scope = OnboardingScope::class, parentScope = ActivityScope::class)
@Inject
public class OnboardingPresenter internal constructor(
    componentContext: ComponentContext,
    private val accountManager: AccountManager,
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    private val datastoreRepository: DatastoreRepository,
    @SimklLoginFlagQualifier
    private val simklLoginFlag: FeatureFlag<Boolean>,
    private val subscriptionManager: SubscriptionManager,
    private val observeTrendingShowsInteractor: ObserveTrendingShowsInteractor,
    private val observePopularShowsInteractor: ObservePopularShowsInteractor,
    private val localizer: Localizer,
) : Onboarding, ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val _state = MutableStateFlow(
        stateKeeper.consume(SAVED_ONBOARDING_KEY, SavedOnboarding.serializer()).toState(),
    )
    public val state: StateFlow<OnboardingState> = _state.asStateFlow()

    public val stateValue: Value<OnboardingState> = state.asValue(coroutineScope)

    private val isPermissionAnswerPending = MutableStateFlow(_state.value.isRequestingPermission)

    private val backCallback = BackCallback(isEnabled = false) { openPreviousPage() }

    init {
        backHandler.register(backCallback)
        stateKeeper.register(SAVED_ONBOARDING_KEY, SavedOnboarding.serializer()) { _state.value.toSaved() }
        observeBackAvailability()
        observeConnection()
        observeTheme()
        observeAvailableThemes()
        observePermissionAnswer()
        observeProviders()
        observeAuthError()
        observeSignIn()
        observePosters()
    }

    public fun dispatch(action: OnboardingAction) {
        when (action) {
            OnboardingGetStartedClicked -> openPageAfter(OnboardingPage.WELCOME)
            OnboardingSkipClicked -> skipOnboarding()
            OnboardingBackClicked -> openPreviousPage()
            is OnboardingThemeSelected -> selectTheme(action.theme)
            OnboardingThemeContinueClicked -> openPageAfter(OnboardingPage.THEME)
            is OnboardingCrashReportsToggled -> _state.update { it.copy(crashReportsEnabled = action.enabled) }
            is OnboardingUsageSharingToggled -> _state.update { it.copy(usageSharingEnabled = action.enabled) }
            OnboardingPrivacyContinueClicked -> storePrivacyChoices()
            OnboardingEnableNotificationsClicked -> requestNotificationPermission()
            OnboardingSkipNotificationsClicked -> skipNotifications()
            is OnboardingProviderClicked -> signIn(action.provider)
            OnboardingSkipSignInClicked -> skipSignIn()
            is OnboardingMessageShown -> clearAuthError()
        }
    }

    private fun observeConnection() {
        coroutineScope.launch {
            accountManager.isConnected
                .onStart {
                    if (!_state.value.arePagesDecided()) readPrivacyChoices()
                    accountManager.awaitStoredLogins()
                }
                .collect { isConnected -> onConnectionChanged(isConnected) }
        }
    }

    private fun onConnectionChanged(isConnected: Boolean) {
        val state = _state.value
        if (!state.arePagesDecided()) {
            val pages = if (isConnected) OnboardingPage.entries - OnboardingPage.SIGN_IN else OnboardingPage.entries
            _state.update { it.copy(pages = pages.toImmutableList()) }
        } else if (isConnected && OnboardingPage.SIGN_IN in state.pages) {
            completeOnboarding()
        }
    }

    private fun observeBackAvailability() {
        coroutineScope.launch {
            _state.collect { state ->
                backCallback.isEnabled = state.currentPage != OnboardingPage.WELCOME
            }
        }
    }

    private fun selectTheme(theme: Theme) {
        if (theme in _state.value.themes) datastoreRepository.saveTheme(AppTheme.valueOf(theme.name))
    }

    private fun observePosters() {
        observeTrendingShowsInteractor(Unit)
        observePopularShowsInteractor(Unit)

        coroutineScope.launch {
            combine(observeTrendingShowsInteractor.flow, observePopularShowsInteractor.flow) { trending, popular ->
                (trending + popular).mapNotNull { show -> show.toPoster() }
            }.collect { posters ->
                _state.update { it.copy(posters = posters.inPlacesOf(it.posters)) }
            }
        }
    }

    private fun observeAvailableThemes() {
        coroutineScope.launch {
            subscriptionManager.observeAccess(SubscriptionFeature.CustomThemes).collect { hasCustomThemes ->
                _state.update { it.copy(themes = availableThemes(hasCustomThemes)) }
            }
        }
    }

    private fun observeTheme() {
        coroutineScope.launch {
            datastoreRepository.observeTheme().collect { appTheme ->
                _state.update { it.copy(theme = Theme.valueOf(appTheme.name)) }
            }
        }
    }

    private suspend fun readPrivacyChoices() {
        val crashReportsEnabled = datastoreRepository.observeCrashReportingEnabled().first()
        val usageSharingEnabled = datastoreRepository.observeUsageSharingEnabled().first()
        _state.update { it.copy(crashReportsEnabled = crashReportsEnabled, usageSharingEnabled = usageSharingEnabled) }
    }

    private fun storePrivacyChoices() {
        val choices = _state.value
        if (choices.currentPage != OnboardingPage.PRIVACY) return
        coroutineScope.launch {
            datastoreRepository.setCrashReportingEnabled(choices.crashReportsEnabled)
            if (choices.showUsageSharing) datastoreRepository.setUsageSharingEnabled(choices.usageSharingEnabled)
            openPageAfter(OnboardingPage.PRIVACY)
        }
    }

    private fun requestNotificationPermission() {
        if (_state.value.currentPage != OnboardingPage.NOTIFICATIONS || _state.value.isRequestingPermission) return
        _state.update { it.copy(isRequestingPermission = true) }
        coroutineScope.launch {
            datastoreRepository.setRequestNotificationPermission(true)
            isPermissionAnswerPending.value = true
        }
    }

    private fun observePermissionAnswer() {
        coroutineScope.launch {
            isPermissionAnswerPending
                .flatMapLatest { isPending ->
                    if (isPending) datastoreRepository.observeRequestNotificationPermission() else emptyFlow()
                }
                .filterNot { isRequested -> isRequested }
                .collect {
                    isPermissionAnswerPending.value = false
                    _state.update { it.copy(isRequestingPermission = false) }
                    openPageAfter(OnboardingPage.NOTIFICATIONS)
                }
        }
    }

    private fun skipNotifications() {
        if (_state.value.currentPage != OnboardingPage.NOTIFICATIONS || _state.value.isRequestingPermission) return
        openPageAfter(OnboardingPage.NOTIFICATIONS)
        coroutineScope.launch { datastoreRepository.setNotificationPermissionAsked(true) }
    }

    private fun observeProviders() {
        coroutineScope.launch {
            simklLoginFlag.observe().collect { isSimklEnabled ->
                val providers = authProviderOptions(localizer, isSimklEnabled)
                    .map { option -> OnboardingAuthProvider(option.provider.toOnboardingSyncProvider(), option.label) }
                    .toImmutableList()
                _state.update { it.copy(providers = providers) }
            }
        }
    }

    private fun signIn(provider: OnboardingSyncProvider) {
        if (_state.value.currentPage != OnboardingPage.SIGN_IN || _state.value.signingInProvider != null) return
        _state.update { it.copy(signingInProvider = provider) }
    }

    private fun observeSignIn() {
        coroutineScope.launch {
            _state.map { it.signingInProvider }
                .distinctUntilChanged()
                .flatMapLatest { provider -> if (provider == null) emptyFlow() else launchSignIn(provider) }
                .collect { _state.update { it.copy(signingInProvider = null) } }
        }
    }

    private fun launchSignIn(provider: OnboardingSyncProvider): Flow<AuthError> =
        accountManager.authError
            .filterNotNull()
            .onStart {
                accountManager.setAuthError(null)
                authManagers[provider.toSyncProviderSource()]?.launchWebView()
            }

    private fun observeAuthError() {
        coroutineScope.launch {
            accountManager.authError.collect { error ->
                _state.update { it.copy(message = error?.toUiMessage(localizer)) }
            }
        }
    }

    private fun clearAuthError() {
        coroutineScope.launch { accountManager.setAuthError(null) }
    }

    private fun skipSignIn() {
        if (_state.value.signingInProvider != null) return
        openPageAfter(OnboardingPage.SIGN_IN)
    }

    private fun skipOnboarding() {
        if (_state.value.currentPage != OnboardingPage.WELCOME) return
        coroutineScope.launch {
            datastoreRepository.setNotificationPermissionAsked(true)
            datastoreRepository.setOnboardingCompleted(true)
        }
    }

    private fun openPageAfter(page: OnboardingPage) {
        val state = _state.value
        if (!state.arePagesDecided() || state.currentPage != page) return

        val nextPage = state.pages.getOrNull(state.pages.indexOf(page) + 1)
        if (nextPage == null) {
            completeOnboarding()
        } else {
            _state.update { it.copy(currentPage = nextPage) }
        }
    }

    private fun openPreviousPage() {
        val state = _state.value
        if (state.signingInProvider != null || state.isRequestingPermission) return
        val previousPage = state.pages.getOrNull(state.pages.indexOf(state.currentPage) - 1) ?: return
        _state.update { it.copy(currentPage = previousPage) }
    }

    private fun completeOnboarding() {
        coroutineScope.launch { datastoreRepository.setOnboardingCompleted(true) }
    }
}

private const val SAVED_ONBOARDING_KEY = "SavedOnboarding"
private const val MAX_POSTERS = 40

private fun ShowEntity.toPoster(): OnboardingPoster? =
    posterPath?.let { posterUrl -> OnboardingPoster(showId = showId, posterUrl = posterUrl) }

private fun List<OnboardingPoster>.inPlacesOf(shown: List<OnboardingPoster>): ImmutableList<OnboardingPoster> {
    val current = associateBy { poster -> poster.showId }
    val shownIds = shown.map { poster -> poster.showId }.toSet()
    val (kept, new) = current.values.partition { poster -> poster.showId in shownIds }
    val freePlaces = shown.size - kept.size
    val places = shown.map { poster -> current[poster.showId] }
    val replacements = places.indices.filter { places[it] == null }.zip(new).toMap()
    return (places.mapIndexedNotNull { index, poster -> poster ?: replacements[index] } + new.drop(freePlaces))
        .take(MAX_POSTERS)
        .toImmutableList()
}

@Serializable
private data class SavedOnboarding(
    val pages: List<OnboardingPage>,
    val currentPage: OnboardingPage,
    val crashReportsEnabled: Boolean,
    val usageSharingEnabled: Boolean,
    val isRequestingPermission: Boolean,
)

private fun SavedOnboarding?.toState(): OnboardingState {
    val state = OnboardingState(privacyPolicyUrl = PRIVACY_POLICY_URL)
    if (this == null) return state
    return state.copy(
        pages = pages.toImmutableList(),
        currentPage = currentPage,
        crashReportsEnabled = crashReportsEnabled,
        usageSharingEnabled = usageSharingEnabled,
        isRequestingPermission = isRequestingPermission,
    )
}

private fun OnboardingState.arePagesDecided(): Boolean = pages.size > 1

private fun OnboardingState.toSaved(): SavedOnboarding = SavedOnboarding(
    pages = pages,
    currentPage = currentPage,
    crashReportsEnabled = crashReportsEnabled,
    usageSharingEnabled = usageSharingEnabled,
    isRequestingPermission = isRequestingPermission,
)

private fun SyncProviderSource.toOnboardingSyncProvider(): OnboardingSyncProvider = when (this) {
    SyncProviderSource.TRAKT -> OnboardingSyncProvider.TRAKT
    SyncProviderSource.SIMKL -> OnboardingSyncProvider.SIMKL
}

private fun OnboardingSyncProvider.toSyncProviderSource(): SyncProviderSource = when (this) {
    OnboardingSyncProvider.TRAKT -> SyncProviderSource.TRAKT
    OnboardingSyncProvider.SIMKL -> SyncProviderSource.SIMKL
}
