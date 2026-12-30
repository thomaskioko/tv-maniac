package com.thomaskioko.tvmaniac.onboarding.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackCallback
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.user.PRIVACY_POLICY_URL
import com.thomaskioko.tvmaniac.domain.user.authProviderOptions
import com.thomaskioko.tvmaniac.domain.user.toUiMessage
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.SimklLoginFlagQualifier
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.onboarding.nav.scope.OnboardingScope
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@ChildPresenter(scope = OnboardingScope::class, parentScope = ActivityScope::class)
@Inject
public class OnboardingPresenter internal constructor(
    componentContext: ComponentContext,
    private val accountManager: AccountManager,
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    private val datastoreRepository: DatastoreRepository,
    @SimklLoginFlagQualifier
    private val simklLoginFlag: FeatureFlag<Boolean>,
    private val localizer: Localizer,
) : Onboarding, ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val saved = stateKeeper.consume(SAVED_ONBOARDING_KEY, SavedOnboarding.serializer())
    private var arePrivacyChoicesRead = saved?.arePrivacyChoicesRead == true

    private val _state = MutableStateFlow(saved.toState())
    public val state: StateFlow<OnboardingState> = _state.asStateFlow()

    public val stateValue: Value<OnboardingState> = state.asValue(coroutineScope)

    private val backCallback = BackCallback(isEnabled = false) { openPreviousPage() }

    init {
        backHandler.register(backCallback)
        stateKeeper.register(SAVED_ONBOARDING_KEY, SavedOnboarding.serializer()) { _state.value.toSaved(arePrivacyChoicesRead) }
        observeBackAvailability()
        decidePages()
        observeTheme()
        observeProviders()
        observeAuthError()
    }

    public fun dispatch(action: OnboardingAction) {
        when (action) {
            OnboardingGetStartedClicked -> openPageAfter(OnboardingPage.WELCOME)
            is OnboardingThemeSelected -> datastoreRepository.saveTheme(action.theme.toAppTheme())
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

    private fun decidePages() {
        coroutineScope.launch {
            if (!arePrivacyChoicesRead) readPrivacyChoices()
            accountManager.awaitStoredLogins()
            val isSignedIn = accountManager.isConnected.first()
            val pages = if (isSignedIn) OnboardingPage.entries - OnboardingPage.SIGN_IN else OnboardingPage.entries
            _state.update { it.copy(pages = pages.toImmutableList()) }
            if (_state.value.isRequestingPermission) awaitPermissionAnswer()
            if (_state.value.currentPage !in pages) completeOnboarding()
            if (!isSignedIn) {
                accountManager.isConnected.first { it }
                completeOnboarding()
            }
        }
    }

    private fun observeBackAvailability() {
        coroutineScope.launch {
            _state.collect { state ->
                backCallback.isEnabled = state.currentPage != OnboardingPage.WELCOME
            }
        }
    }

    private fun observeTheme() {
        coroutineScope.launch {
            datastoreRepository.observeTheme().collect { appTheme ->
                _state.update { it.copy(theme = appTheme.toOnboardingTheme()) }
            }
        }
    }

    private suspend fun readPrivacyChoices() {
        val crashReportsEnabled = datastoreRepository.observeCrashReportingEnabled().first()
        val usageSharingEnabled = datastoreRepository.observeUsageSharingEnabled().first()
        _state.update { it.copy(crashReportsEnabled = crashReportsEnabled, usageSharingEnabled = usageSharingEnabled) }
        arePrivacyChoicesRead = true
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
            awaitPermissionAnswer()
        }
    }

    private fun awaitPermissionAnswer() {
        coroutineScope.launch {
            datastoreRepository.observeRequestNotificationPermission().first { isRequested -> !isRequested }
            _state.update { it.copy(isRequestingPermission = false) }
            openPageAfter(OnboardingPage.NOTIFICATIONS)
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
        coroutineScope.launch {
            accountManager.setAuthError(null)
            authManagers[provider.toSyncProviderSource()]?.launchWebView()
            accountManager.authError.filterNotNull().first()
            _state.update { it.copy(signingInProvider = null) }
        }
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

    private fun openPageAfter(page: OnboardingPage) {
        val state = _state.value
        val arePagesDecided = state.pages.size > 1
        if (!arePagesDecided || state.currentPage != page) return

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

@Serializable
private data class SavedOnboarding(
    val currentPage: OnboardingPage,
    val arePrivacyChoicesRead: Boolean,
    val crashReportsEnabled: Boolean,
    val usageSharingEnabled: Boolean,
    val isRequestingPermission: Boolean,
)

private fun SavedOnboarding?.toState(): OnboardingState {
    val state = OnboardingState(privacyPolicyUrl = PRIVACY_POLICY_URL)
    if (this == null) return state
    return state.copy(
        currentPage = currentPage,
        crashReportsEnabled = crashReportsEnabled,
        usageSharingEnabled = usageSharingEnabled,
        isRequestingPermission = isRequestingPermission,
    )
}

private fun OnboardingState.toSaved(arePrivacyChoicesRead: Boolean): SavedOnboarding = SavedOnboarding(
    currentPage = currentPage,
    arePrivacyChoicesRead = arePrivacyChoicesRead,
    crashReportsEnabled = crashReportsEnabled,
    usageSharingEnabled = usageSharingEnabled,
    isRequestingPermission = isRequestingPermission,
)

private fun AppTheme.toOnboardingTheme(): OnboardingTheme? = when (this) {
    AppTheme.SYSTEM_THEME -> OnboardingTheme.SYSTEM
    AppTheme.LIGHT_THEME -> OnboardingTheme.LIGHT
    AppTheme.DARK_THEME -> OnboardingTheme.DARK
    else -> null
}

private fun OnboardingTheme.toAppTheme(): AppTheme = when (this) {
    OnboardingTheme.SYSTEM -> AppTheme.SYSTEM_THEME
    OnboardingTheme.LIGHT -> AppTheme.LIGHT_THEME
    OnboardingTheme.DARK -> AppTheme.DARK_THEME
}

private fun SyncProviderSource.toOnboardingSyncProvider(): OnboardingSyncProvider = when (this) {
    SyncProviderSource.TRAKT -> OnboardingSyncProvider.TRAKT
    SyncProviderSource.SIMKL -> OnboardingSyncProvider.SIMKL
}

private fun OnboardingSyncProvider.toSyncProviderSource(): SyncProviderSource = when (this) {
    OnboardingSyncProvider.TRAKT -> SyncProviderSource.TRAKT
    OnboardingSyncProvider.SIMKL -> SyncProviderSource.SIMKL
}
