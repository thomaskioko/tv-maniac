package com.thomaskioko.tvmaniac.presenter.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreateSimple
import com.thomaskioko.root.model.AppUiState
import com.thomaskioko.root.model.NotificationPermissionState
import com.thomaskioko.root.nav.NotificationRationale
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.TokenRefreshResult
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asFlow
import com.thomaskioko.tvmaniac.core.base.extensions.asStateFlow
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.componentCoroutineScope
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.base.extensions.minTrueDuration
import com.thomaskioko.tvmaniac.core.connectivity.api.InternetConnectionChecker
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLinkParser
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.debug.nav.DebugRoute
import com.thomaskioko.tvmaniac.domain.episode.ResolveEpisodeIdInteractor
import com.thomaskioko.tvmaniac.domain.episode.ResolveEpisodeIdParams
import com.thomaskioko.tvmaniac.domain.logout.LogoutInteractor
import com.thomaskioko.tvmaniac.domain.user.UpdateUserProfileData
import com.thomaskioko.tvmaniac.domain.whatsnew.WhatsNewInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.home.nav.HomeTabs
import com.thomaskioko.tvmaniac.home.nav.HomeTabsFactory
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.NavDestination
import com.thomaskioko.tvmaniac.navigation.NavRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.ScreenDestination
import com.thomaskioko.tvmaniac.navigation.SheetChild
import com.thomaskioko.tvmaniac.navigation.SheetDestination
import com.thomaskioko.tvmaniac.navigation.SingleChildSlot
import com.thomaskioko.tvmaniac.onboarding.nav.Onboarding
import com.thomaskioko.tvmaniac.onboarding.nav.OnboardingFactory
import com.thomaskioko.tvmaniac.presenter.root.model.ConnectivityBannerState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastState
import com.thomaskioko.tvmaniac.presenter.root.model.ToastType
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.whatsnew.nav.WhatsNewRoute
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.AppRoot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import com.thomaskioko.tvmaniac.syncstate.api.SyncError as SyncStateError

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class, ExperimentalObjCRefinement::class)
@HiddenFromObjC
@AppRoot(parentScope = ActivityScope::class)
@AssistedInject
public class DefaultRootPresenter internal constructor(
    @Assisted componentContext: ComponentContext,
    private val navigator: Navigator,
    private val navDestinations: Set<NavDestination<*>>,
    homeTabsFactory: HomeTabsFactory,
    onboardingFactory: OnboardingFactory,
    private val notificationRationale: NotificationRationale,
    private val accountManager: AccountManager,
    private val updateUserProfileData: UpdateUserProfileData,
    private val logoutInteractor: LogoutInteractor,
    private val resolveEpisodeIdInteractor: ResolveEpisodeIdInteractor,
    private val deepLinkParser: DeepLinkParser,
    private val logger: Logger,
    private val datastoreRepository: DatastoreRepository,
    private val syncObserver: SyncObserver,
    private val localizer: Localizer,
    private val errorToStringMapper: ErrorToStringMapper,
    private val internetConnectionChecker: InternetConnectionChecker,
    private val whatsNewInteractor: WhatsNewInteractor,
    appMetadata: AppMetadata,
) : RootPresenter, ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private var episodeLinkJob: Job? = null

    private val profileLoadingState = ObservableLoadingCounter()
    private val syncErrorMessages = UiMessageManager()
    private val uiState = MutableStateFlow(RootUiState())
    private val connectivityBanner = MutableStateFlow(ConnectivityBannerState.Hidden)
    private val launchCheckEnded = MutableStateFlow(false)
    private val appBuild = "${appMetadata.versionName}+${appMetadata.versionCode}"
    private val checkSavedByThisBuild =
        stateKeeper.consume(WHATS_NEW_CHECK_KEY, SavedWhatsNewCheck.serializer())?.takeIf { it.build == appBuild }
    private var hasOpenedWhatsNew = checkSavedByThisBuild?.hasOpened == true
    private val whatsNewCheck = instanceKeeper.getOrCreateSimple(key = "whatsNewCheck") { WhatsNewCheck() }
    private val heldDeepLink = instanceKeeper.getOrCreateSimple(key = "heldDeepLink") { MutableStateFlow<DeepLink?>(null) }

    init {
        coroutineScope.launch {
            accountManager.isConnected
                .debounce(200.milliseconds)
                .distinctUntilChanged()
                .filter { it }
                .collect { refreshUserProfile() }
        }

        coroutineScope.launch {
            SyncProviderSource.entries.map { provider ->
                accountManager.authError(provider)
                    .filterIsInstance<AuthError.TokenExpired>()
                    .filter { accountManager.getActiveProvider().let { active -> active == null || active == provider } }
            }.merge()
                .collectLatest {
                    when (accountManager.refreshActiveTokens()) {
                        is TokenRefreshResult.Success -> accountManager.setAuthError(null)
                        else -> logoutInteractor.executeSync(Unit)
                    }
                }
        }

        coroutineScope.launch {
            internetConnectionChecker.observeConnection()
                .debounce(CONNECTIVITY_DEBOUNCE)
                .distinctUntilChanged()
                .collectLatest { connected ->
                    if (connected) {
                        if (connectivityBanner.value == ConnectivityBannerState.Offline) {
                            connectivityBanner.value = ConnectivityBannerState.BackOnline
                            delay(MIN_STATUS_DISPLAY)
                        }
                        connectivityBanner.value = ConnectivityBannerState.Hidden
                    } else {
                        connectivityBanner.value = ConnectivityBannerState.Offline
                    }
                }
        }

        coroutineScope.launch {
            syncObserver.errors.collect { error ->
                when (error) {
                    is SyncStateError.AccountLimitExceeded -> uiState.update { it.copy(accountLimitErrorOccurred = true) }
                    is SyncStateError.FollowRejected -> accountManager.getActiveProvider()?.let { provider ->
                        syncErrorMessages.emitMessageIfAbsent(
                            UiMessage(
                                message = localizer.getPlural(
                                    key = PluralsResourceKey.SyncFollowRejected,
                                    quantity = error.showCount,
                                    provider.displayName,
                                    error.showCount,
                                ),
                            ),
                        )
                    }
                    is SyncStateError.ListShowRejected -> accountManager.getActiveProvider()?.let { provider ->
                        syncErrorMessages.emitMessageIfAbsent(
                            UiMessage(
                                message = localizer.getPlural(
                                    key = PluralsResourceKey.SyncListShowRejected,
                                    quantity = error.showCount,
                                    provider.displayName,
                                    error.showCount,
                                ),
                            ),
                        )
                    }
                    is SyncStateError.MarkWatchedFailed -> showSyncError(error.cause, ErrorAction.MarkWatched)
                    is SyncStateError.BatchMarkFailed -> showSyncError(error.cause, ErrorAction.MarkWatched)
                    is SyncStateError.MarkUnwatchedFailed -> showSyncError(error.cause, ErrorAction.MarkUnwatched)
                    is SyncStateError.BackgroundSyncFailed -> showSyncError(error.cause, ErrorAction.Sync)
                }
            }
        }
    }

    private fun showSyncError(cause: Throwable, action: ErrorAction) {
        if (cause.toSyncError() is SyncError.Retryable) return
        syncErrorMessages.emitMessageIfAbsent(UiMessage(message = errorToStringMapper.mapError(cause, action)))
    }

    private suspend fun refreshUserProfile() {
        updateUserProfileData(UpdateUserProfileData.Params(forceRefresh = false))
            .collectStatus(profileLoadingState, logger)
    }

    override val homeTabs: HomeTabs = homeTabsFactory.create(this)

    private val sheetSlotRouter: Value<ChildSlot<*, SheetChild>> = navigator.buildOverlaySlot(
        componentContext = this,
        childFactory = ::createOverlay,
    )

    init {
        if (checkSavedByThisBuild == null) dismissWhatsNew()
    }

    override val episodeSheetSlot: StateFlow<ChildSlot<*, SheetChild>> =
        sheetSlotRouter.asStateFlow(componentContext.componentCoroutineScope())

    override val episodeSheetSlotValue: Value<ChildSlot<*, SheetChild>> =
        episodeSheetSlot.asValue(coroutineScope)

    private val onboardingChildSlot = SingleChildSlot(
        componentContext = this,
        key = "OnboardingSlot",
        childFactory = onboardingFactory::create,
    )

    private val isHomeVisible: Flow<Boolean> =
        kotlinx.coroutines.flow.combine(launchCheckEnded, onboardingChildSlot.value.asFlow()) { checkEnded, slot ->
            checkEnded && slot.child == null
        }

    override val onboardingSlot: StateFlow<ChildSlot<*, Onboarding>> =
        onboardingChildSlot.value.asStateFlow(coroutineScope)

    override val onboardingSlotValue: Value<ChildSlot<*, Onboarding>> =
        onboardingSlot.asValue(coroutineScope)

    init {
        coroutineScope.launch {
            observeShouldShowOnboarding().collect { shouldShow ->
                if (shouldShow) openOnboarding() else closeOnboarding()
            }
        }

        coroutineScope.launch {
            kotlinx.coroutines.flow.combine(accountManager.isConnected, isHomeVisible) { isConnected, isHomeVisible ->
                isConnected && isHomeVisible
            }
                .debounce(500.milliseconds)
                .distinctUntilChanged()
                .filter { it }
                .take(1)
                .collect { notificationRationale.showIfNeeded() }
        }

        stateKeeper.register(WHATS_NEW_CHECK_KEY, SavedWhatsNewCheck.serializer()) {
            SavedWhatsNewCheck(build = appBuild, hasOpened = hasOpenedWhatsNew)
        }

        if (!hasOpenedWhatsNew) {
            coroutineScope.launch { openWhatsNewAfterUpdate() }
        }
    }

    private suspend fun openWhatsNewAfterUpdate() {
        if (!whatsNewInteractor.shouldShow()) return
        accountManager.awaitStoredLogins()
        delay(WHATS_NEW_DELAY)
        if (!whatsNewInteractor.shouldShow()) return
        val isNotificationPromptUp = datastoreRepository.observeShowNotificationRationale().first() ||
            datastoreRepository.observeRequestNotificationPermission().first()
        val canShowWhatsNew = !isNotificationPromptUp &&
            !whatsNewCheck.isOver &&
            onboardingChildSlot.value.value.child == null &&
            sheetSlotRouter.value.child == null
        whatsNewCheck.isOver = true
        if (canShowWhatsNew) {
            hasOpenedWhatsNew = true
            navigator.navigateTo(WhatsNewRoute)
        }
    }

    private fun observeShouldShowOnboarding(): Flow<Boolean> =
        datastoreRepository.observeOnboardingCompleted()
            .onEach { isCompleted -> if (!isCompleted) accountManager.awaitStoredLogins() }
            .map { isCompleted -> !isCompleted }
            .catch { error ->
                emit(false)
                throw error
            }
            .distinctUntilChanged()

    private fun openOnboarding() {
        onboardingChildSlot.show()
        launchCheckEnded.value = true
        coroutineScope.launch { datastoreRepository.setShowNotificationRationale(false) }
    }

    private fun closeOnboarding() {
        onboardingChildSlot.dismiss()
        launchCheckEnded.value = true
        heldDeepLink.getAndUpdate { null }?.let(::onDeepLink)
    }

    override val appUiState: StateFlow<AppUiState> =
        combine(
            datastoreRepository.observeTheme(),
            datastoreRepository.observeHapticFeedbackEnabled(),
            datastoreRepository.observeBlurUnwatchedEpisodeImages(),
            datastoreRepository.observeHeaderMotionEnabled(),
            datastoreRepository.observeFontSizePercent(),
            datastoreRepository.observePosterWidth(),
            datastoreRepository.observeLandscapeWidth(),
            datastoreRepository.observePosterCornerStyle(),
            launchCheckEnded.filter { it },
        ) { theme, hapticFeedbackEnabled, blurImage, headerMotionEnabled, fontSizePercent, posterWidth, landscapeWidth, posterCornerStyle, _ ->
            AppUiState(
                isFetching = false,
                appTheme = theme.toTheme(),
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                blurImage = blurImage,
                headerMotionEnabled = headerMotionEnabled,
                fontSizePercent = fontSizePercent,
                posterWidthScale = posterWidth.scale,
                landscapeWidthScale = landscapeWidth.scale,
                posterCornerRadius = posterCornerStyle.cornerRadius,
            )
        }
            .stateIn(
                scope = coroutineScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = AppUiState(),
            )

    override val appUiStateValue: Value<AppUiState> = appUiState.asValue(coroutineScope)

    // TODO:: Move notification rationale to it's own feature.
    override val notificationPermissionState: StateFlow<NotificationPermissionState> =
        kotlinx.coroutines.flow.combine(
            datastoreRepository.observeShowNotificationRationale(),
            datastoreRepository.observeRequestNotificationPermission(),
            isHomeVisible,
        ) { showRationale, requestPermission, canShowRationale ->
            NotificationPermissionState(
                showRationale = showRationale && canShowRationale,
                requestPermission = requestPermission,
            )
        }
            .stateIn(
                scope = coroutineScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = NotificationPermissionState(),
            )

    override val notificationPermissionStateValue: Value<NotificationPermissionState> =
        notificationPermissionState.asValue(coroutineScope)

    override val syncIndicatorVisible: StateFlow<Boolean> =
        syncObserver.isSyncing
            .minTrueDuration(MIN_STATUS_DISPLAY)
            .distinctUntilChanged()
            .stateIn(
                scope = coroutineScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = false,
            )

    override val syncIndicatorVisibleValue: Value<Boolean> =
        syncIndicatorVisible.asValue(coroutineScope)

    override val toastState: StateFlow<ToastState> = syncErrorMessages.message
        .map { errorMessage ->
            if (errorMessage != null) {
                ToastState(
                    message = errorMessage.message,
                    type = ToastType.Error,
                    persistent = false,
                    id = errorMessage.id,
                )
            } else {
                ToastState()
            }
        }
        .distinctUntilChanged()
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ToastState(),
        )

    override val toastStateValue: Value<ToastState> = toastState.asValue(coroutineScope)

    override val accountLimitBannerVisible: StateFlow<Boolean> = uiState
        .map { state -> state.accountLimitErrorOccurred && !state.accountLimitBannerDismissed }
        .distinctUntilChanged()
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    override val accountLimitBannerVisibleValue: Value<Boolean> =
        accountLimitBannerVisible.asValue(coroutineScope)

    override val connectivityBannerState: StateFlow<ConnectivityBannerState> = connectivityBanner.asStateFlow()

    override val connectivityBannerStateValue: Value<ConnectivityBannerState> =
        connectivityBannerState.asValue(coroutineScope)

    override fun onRationaleAccepted() {
        coroutineScope.launch {
            datastoreRepository.setRequestNotificationPermission(true)
            datastoreRepository.setShowNotificationRationale(false)
        }
    }

    override fun onRationaleDismissed() {
        coroutineScope.launch {
            datastoreRepository.setShowNotificationRationale(false)
            datastoreRepository.setNotificationPermissionAsked(true)
        }
    }

    override fun onNotificationPermissionResult(granted: Boolean) {
        coroutineScope.launch {
            datastoreRepository.setNotificationPermissionAsked(true)
            datastoreRepository.setRequestNotificationPermission(false)
            if (granted) {
                datastoreRepository.setEpisodeNotificationsEnabled(true)
            }
        }
    }

    override fun onDeepLinkUrl(url: String?) {
        val destination = deepLinkParser.parse(url) ?: return
        onDeepLink(destination)
    }

    override fun onDeepLink(destination: DeepLink) {
        whatsNewCheck.isOver = true
        episodeLinkJob?.cancel()
        if (!launchCheckEnded.value || onboardingChildSlot.value.value.child != null) {
            heldDeepLink.value = destination
            return
        }
        dismissWhatsNew()
        when (destination) {
            is DeepLink.ShowDetails -> {
                navigator.navigateTo(
                    ShowDetailsRoute(
                        param = ShowDetailsParam(
                            showId = destination.showId,
                            forceRefresh = destination.forceRefresh,
                        ),
                    ),
                )
            }
            is DeepLink.SeasonDetails -> {
                navigator.navigateTo(
                    SeasonDetailsRoute(
                        param = SeasonDetailsUiParam(
                            showId = destination.showId,
                            seasonNumber = destination.seasonNumber,
                            seasonId = destination.seasonId,
                            forceRefresh = destination.forceRefresh,
                        ),
                    ),
                )
            }
            is DeepLink.Episode -> openEpisode(destination)
            is DeepLink.DebugMenu -> {
                navigator.navigateTo(DebugRoute)
            }
        }
    }

    private fun dismissWhatsNew() {
        if (sheetSlotRouter.value.child?.configuration !is WhatsNewRoute) return
        hasOpenedWhatsNew = false
        navigator.dismissOverlay()
    }

    private fun openEpisode(destination: DeepLink.Episode) {
        navigator.dismissOverlay()
        episodeLinkJob = coroutineScope.launch {
            val episodeId = resolveEpisodeIdInteractor.executeSync(
                ResolveEpisodeIdParams(
                    showId = destination.showId,
                    seasonNumber = destination.seasonNumber,
                    episodeNumber = destination.episodeNumber,
                ),
            )
            navigator.navigateTo(
                episodeId?.let { EpisodeDetailsRoute(param = EpisodeDetailsParam(episodeId = it)) }
                    ?: ShowDetailsRoute(param = ShowDetailsParam(showId = destination.showId)),
            )
        }
    }

    private fun createOverlay(
        route: NavRoute,
        componentContext: ComponentContext,
    ): SheetChild {
        val destination = navDestinations
            .filterIsInstance<NavDestination.Overlay<*>>()
            .firstOrNull { it.matches(route) }
            ?: error("No NavDestination.Overlay found for route: $route")
        return when (val rootChild = destination.createChild(route, componentContext)) {
            is ScreenDestination<*> -> SheetDestination(rootChild.presenter)
            else -> error(
                "NavDestination.Overlay produced unsupported child for route $route: ${rootChild::class.simpleName}",
            )
        }
    }

    override fun onToastShown(id: Long) {
        coroutineScope.launch {
            syncErrorMessages.clearMessage(id)
        }
    }

    override fun onDismissAccountLimitBanner() {
        uiState.update { it.copy(accountLimitBannerDismissed = true) }
    }

    override fun onDismissOfflineBanner() {
        connectivityBanner.value = ConnectivityBannerState.Hidden
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(componentContext: ComponentContext): DefaultRootPresenter
    }

    private companion object {
        private val MIN_STATUS_DISPLAY = 2_500.milliseconds
        private val CONNECTIVITY_DEBOUNCE = 300.milliseconds
        private val WHATS_NEW_DELAY = 1.seconds
        private const val WHATS_NEW_CHECK_KEY = "WhatsNewCheck"
    }
}

private class WhatsNewCheck(var isOver: Boolean = false)

private data class RootUiState(
    val accountLimitErrorOccurred: Boolean = false,
    val accountLimitBannerDismissed: Boolean = false,
)

@Serializable
private data class SavedWhatsNewCheck(
    val build: String,
    val hasOpened: Boolean,
)

private fun AppTheme.toTheme(): Theme = Theme.valueOf(name)
