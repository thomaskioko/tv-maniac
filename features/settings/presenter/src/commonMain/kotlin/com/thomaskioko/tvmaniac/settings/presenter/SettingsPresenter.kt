package com.thomaskioko.tvmaniac.settings.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.changelog.nav.ChangeLogRoute
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.theme.api.ImageQuality
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.data.backup.api.BackupLocationPermissions
import com.thomaskioko.tvmaniac.data.backup.api.model.RestoreFailure
import com.thomaskioko.tvmaniac.data.backup.api.model.RestoreResult
import com.thomaskioko.tvmaniac.data.backup.api.model.RestoreSummary
import com.thomaskioko.tvmaniac.data.user.api.UserRepository
import com.thomaskioko.tvmaniac.datastore.api.AutoBackupInterval
import com.thomaskioko.tvmaniac.datastore.api.BackupFileName
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.datastore.api.PosterCornerStyle
import com.thomaskioko.tvmaniac.datastore.api.PosterWidth
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import com.thomaskioko.tvmaniac.debug.nav.DebugRoute
import com.thomaskioko.tvmaniac.domain.accountswitcher.ConnectAndSwitchProviderInteractor
import com.thomaskioko.tvmaniac.domain.accountswitcher.PrepareAccountSwitchInteractor
import com.thomaskioko.tvmaniac.domain.backup.AutoBackupResult
import com.thomaskioko.tvmaniac.domain.backup.AutoBackupState
import com.thomaskioko.tvmaniac.domain.backup.BackupNowInteractor
import com.thomaskioko.tvmaniac.domain.backup.ExportBackupInteractor
import com.thomaskioko.tvmaniac.domain.backup.ObserveAutoBackupInteractor
import com.thomaskioko.tvmaniac.domain.backup.RestoreBackupInteractor
import com.thomaskioko.tvmaniac.domain.logout.LogoutInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.ToggleEpisodeNotificationsInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveRewatchSupportInteractor
import com.thomaskioko.tvmaniac.domain.settings.LayoutPreferences
import com.thomaskioko.tvmaniac.domain.settings.ObservePremiumAccessInteractor
import com.thomaskioko.tvmaniac.domain.settings.ObserveSettingsPreferencesInteractor
import com.thomaskioko.tvmaniac.domain.settings.PremiumAccess
import com.thomaskioko.tvmaniac.domain.user.authProviderOptions
import com.thomaskioko.tvmaniac.domain.whatsnew.ChangeLogInteractor
import com.thomaskioko.tvmaniac.domain.whatsnew.WhatsNewInteractor
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.AccountSwitchFlagQualifier
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.settings.nav.SettingsRoute
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsSyncProvider
import com.thomaskioko.tvmaniac.whatsnew.nav.WhatsNewRoute
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

@NavDestination(
    route = SettingsRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@Inject
public class SettingsPresenter internal constructor(
    componentContext: ComponentContext,
    observeSettingsPreferencesInteractor: ObserveSettingsPreferencesInteractor,
    private val observePremiumAccessInteractor: ObservePremiumAccessInteractor,
    private val observeRewatchSupportInteractor: ObserveRewatchSupportInteractor,
    whatsNewInteractor: WhatsNewInteractor,
    changeLogInteractor: ChangeLogInteractor,
    userRepository: UserRepository,
    private val navigator: Navigator,
    private val appMetadata: AppMetadata,
    private val datastoreRepository: DatastoreRepository,
    private val logoutInteractor: LogoutInteractor,
    private val toggleEpisodeNotificationsInteractor: ToggleEpisodeNotificationsInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val localizer: Localizer,
    private val logger: Logger,
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    @AccountSwitchFlagQualifier
    private val accountSwitchFlag: FeatureFlag<Boolean>,
    private val accountManager: AccountManager,
    private val prepareAccountSwitchInteractor: PrepareAccountSwitchInteractor,
    private val connectAndSwitchProviderInteractor: ConnectAndSwitchProviderInteractor,
    private val exportBackupInteractor: ExportBackupInteractor,
    private val restoreBackupInteractor: RestoreBackupInteractor,
    private val backupNowInteractor: BackupNowInteractor,
    private val backupLocationPermissions: BackupLocationPermissions,
    observeAutoBackupInteractor: ObserveAutoBackupInteractor,
    private val labelsMapper: SettingsLabelsMapper,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val authProcessingState = ObservableLoadingCounter()
    private val notificationToggleState = ObservableLoadingCounter()
    private val backupExportState = ObservableLoadingCounter()
    private val accountSwitchState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private var backupFolder: String? = null
    private var premiumThemeJob: Job? = null
    private val changeLogAvailable by lazy { changeLogInteractor.hasReleases }

    private val _state: MutableStateFlow<SettingsState> =
        MutableStateFlow(SettingsState.DEFAULT_STATE)

    private val authProviders = authProviderOptions(localizer).map { it.toSettingsAuthProvider() }.toImmutableList()

    private val backupLabels = BackupSettings(
        exportTitle = localizer.getString(StringResourceKey.SettingsBackupExportTitle),
        exportDescription = localizer.getString(StringResourceKey.SettingsBackupExportDescription),
        importTitle = localizer.getString(StringResourceKey.SettingsBackupImportTitle),
        importDescription = localizer.getString(StringResourceKey.SettingsBackupImportDescription),
    )

    init {
        observeSettingsPreferencesInteractor(Unit)
        observePremiumAccessInteractor(Unit)
        observeRewatchSupportInteractor(Unit)
        observeAutoBackupInteractor(Unit)
        coroutineScope.launch {
            datastoreRepository.observeBackupFolder().collect { backupFolder = it }
        }
    }

    public val state: StateFlow<SettingsState> = combine(
        _state,
        authProcessingState.observable,
        notificationToggleState.observable,
        backupExportState.observable,
        accountSwitchState.observable,
        observeSettingsPreferencesInteractor.flow,
        accountManager.isConnected,
        accountManager.activeProvider.map { it?.toSettingsSyncProvider() },
        uiMessageManager.message,
        userRepository.observeCurrentUser().onStart { emit(null) },
        accountSwitchFlag.observe(),
        observePremiumAccessInteractor.flow,
        observeRewatchSupportInteractor.flow.onStart { emit(true) },
        observeAutoBackupInteractor.flow,
    ) { currentState, isProcessingAuth, isTogglingNotifications, isExportingBackup, isSwitchingAccount,
        preferences, isLoggedIn, activeProvider, message, userProfile, accountSwitchEnabled, premiumAccess, supportsRewatch,
        autoBackup,
        ->
        val username = userProfile?.let { it.fullName ?: it.username }
        val switchTarget = resolveSwitchTarget(isLoggedIn, activeProvider, accountSwitchEnabled)
        val merged = currentState.copy(
            isLoading = false,
            isUpdating = isProcessingAuth || isTogglingNotifications,
            isProcessingAuth = isProcessingAuth,
            isSwitching = isSwitchingAccount,
            imageQuality = preferences.imageQuality,
            theme = preferences.theme.toThemeModel(),
            openTrailersInYoutube = preferences.openTrailersInYoutube,
            includeSpecials = preferences.includeSpecials,
            quickRateEnabled = preferences.quickRateEnabled,
            customWatchDateEnabled = preferences.customWatchDateEnabled,
            multiplePlaysEnabled = preferences.multiplePlaysEnabled,
            whatsNewEnabled = preferences.whatsNewEnabled,
            isAuthenticated = isLoggedIn,
            activeProvider = activeProvider,
            activeProviderName = activeProvider?.displayName,
            accountConnectedDescription = activeProvider?.let { connectedDescription(it) },
            switchTargetProvider = switchTarget,
            switchActionLabel = switchTarget?.let {
                localizer.getString(StringResourceKey.LabelAccountSwitchAction, it.displayName)
            },
            backgroundSyncEnabled = preferences.backgroundSyncEnabled,
            lastSyncDate = preferences.lastSyncDate,
            showLastSyncDate = preferences.showLastSyncDate,
            versionName = appMetadata.versionName,
            whatsNewAvailable = whatsNewInteractor.hasHighlights,
            changeLogAvailable = changeLogAvailable,
            episodeNotificationsEnabled = preferences.episodeNotificationsEnabled,
            crashReportingEnabled = preferences.crashReportingEnabled,
            hapticFeedbackEnabled = preferences.layout.hapticFeedbackEnabled,
            newestSeasonFirst = preferences.layout.seasonSortOrder == SeasonSortOrder.NEWEST_FIRST,
            blurImage = preferences.layout.blurImage,
            fontSizePercent = preferences.layout.fontSizePercent,
            widgetTheme = preferences.widgetTheme?.toThemeModel(),
            isDebugMenuEnabled = preferences.debugMenuEnabled,
            message = message,
            premium = labelsMapper.toPremiumState(premiumAccess),
            multiplePlaysSyncNotice = labelsMapper.rewatchSyncNotice(supportsRewatch),
            backup = backupLabels.copy(
                isExporting = isExportingBackup,
                isImporting = currentState.backup.isImporting,
                awaitingDestination = currentState.backup.awaitingDestination,
                awaitingSource = currentState.backup.awaitingSource,
                syncWithConnectedAccount = currentState.backup.syncWithConnectedAccount,
                choosingAutoBackupLocation = currentState.backup.choosingAutoBackupLocation,
                confirm = currentState.backup.confirm,
                summary = currentState.backup.summary,
                autoBackup = currentState.backup.autoBackup,
            ),
            currentPageTitle = resolvePageTitle(currentState.currentPage),
            rootGroups = buildRootGroups(),
            username = username,
            labels = labelsMapper(
                imageQuality = preferences.imageQuality,
                showLastSyncDate = preferences.showLastSyncDate,
                lastSyncDate = preferences.lastSyncDate,
                versionName = appMetadata.versionName,
                username = username,
                isAuthenticated = isLoggedIn,
            ),
        )
        PendingSettingsState(
            state = merged,
            layout = preferences.layout,
            autoBackup = autoBackup,
        )
    }.map { pending ->
        val merged = pending.state
        merged.copy(
            authProviders = authProviders,
            discoverSectionToggles = buildDiscoverSectionToggles(pending.layout.hiddenDiscoverSections),
            posterWidth = pending.layout.posterWidth.toSettingsPosterWidth(),
            landscapeWidth = pending.layout.landscapeWidth.toSettingsPosterWidth(),
            posterCornerStyle = pending.layout.posterCornerStyle.toSettingsPosterCornerStyle(),
            episodeCardStyle = pending.layout.episodeCardStyle.toSettingsEpisodeCardStyle(),
            backup = merged.backup.copy(
                autoBackup = buildAutoBackupSettings(
                    state = pending.autoBackup,
                    isBackingUp = merged.backup.autoBackup.isBackingUp,
                ),
            ),
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _state.value,
    )

    public val stateValue: Value<SettingsState> = state.asValue(coroutineScope)

    public fun dispatch(action: SettingsActions) {
        when (action) {
            DismissLogoutDialog, ShowLogoutDialog -> toggleLogoutConfirmation()
            VersionClicked -> handleVersionTap()
            WhatsNewClicked -> navigator.navigateTo(WhatsNewRoute(unseenOnly = false))
            ChangeLogClicked -> navigator.navigateTo(ChangeLogRoute)
            BackClicked -> handleBackClicked()
            is OpenSettingsPage -> _state.update { state -> state.copy(currentPage = action.page) }
            AccountLogoutClicked -> {
                coroutineScope.launch {
                    logoutInteractor(Unit)
                        .collectStatus(
                            counter = authProcessingState,
                            logger = logger,
                            uiMessageManager = uiMessageManager,
                            errorToStringMapper = errorToStringMapper,
                            errorAction = ErrorAction.SignOut,
                        )
                }
                toggleLogoutConfirmation()
            }

            is AccountLoginClicked -> {
                coroutineScope.launch {
                    authProcessingState.addLoader()
                    try {
                        authManagers[action.provider.toSyncProviderSource()]?.launchWebView()
                    } finally {
                        authProcessingState.removeLoader()
                    }
                }
            }

            is SwitchProviderClicked -> handleSwitchClicked(action.provider)

            ConfirmSwitchDiscard -> handleConfirmSwitch()

            DismissSwitchDialog -> dismissSwitchDialog()

            is UpgradeToPremiumClicked -> Unit
            is ThemeSelected -> {
                val theme = action.theme.toTheme().toAppTheme()
                premiumThemeJob?.cancel()
                if (action.theme.isPremium) {
                    premiumThemeJob = launchWithAccess({ it.customThemes }) { datastoreRepository.saveTheme(theme) }
                } else {
                    datastoreRepository.saveTheme(theme)
                }
            }

            is ImageQualitySelected -> {
                coroutineScope.launch {
                    datastoreRepository.saveImageQuality(
                        com.thomaskioko.tvmaniac.datastore.api.ImageQuality.valueOf(action.quality.name),
                    )
                }
            }

            is YoutubeToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveOpenTrailersInYoutube(action.enabled)
                }
            }

            is IncludeSpecialsToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveIncludeSpecials(action.enabled)
                }
            }

            is QuickRateToggled -> {
                launchWithAccess({ it.quickRate }) {
                    datastoreRepository.saveQuickRateEnabled(action.enabled)
                }
            }

            is CustomWatchDateToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveCustomWatchDateEnabled(action.enabled)
                }
            }

            is MultiplePlaysToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveMultiplePlaysEnabled(action.enabled)
                }
            }

            is WhatsNewToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveWhatsNewEnabled(action.enabled)
                }
            }

            is BackgroundSyncToggled -> {
                coroutineScope.launch {
                    datastoreRepository.setBackgroundSyncEnabled(action.enabled)
                }
            }
            is EpisodeNotificationsToggled -> {
                launchWithAccess({ it.episodeNotifications }) {
                    toggleEpisodeNotificationsInteractor(
                        ToggleEpisodeNotificationsInteractor.Params(enabled = action.enabled),
                    ).collectStatus(
                        counter = notificationToggleState,
                        logger = logger,
                        uiMessageManager = uiMessageManager,
                        errorToStringMapper = errorToStringMapper,
                        errorAction = ErrorAction.ChangeNotifications,
                    )
                }
            }

            is CrashReportingToggled -> {
                coroutineScope.launch {
                    datastoreRepository.setCrashReportingEnabled(action.enabled)
                }
            }

            is HapticFeedbackToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveHapticFeedbackEnabled(action.enabled)
                }
            }

            is SeasonOrderToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveSeasonSortOrder(
                        if (action.enabled) SeasonSortOrder.NEWEST_FIRST else SeasonSortOrder.OLDEST_FIRST,
                    )
                }
            }

            is BlurUnwatchedToggled -> {
                coroutineScope.launch {
                    datastoreRepository.saveBlurUnwatchedEpisodeImages(action.enabled)
                }
            }

            is DiscoverSectionToggled -> {
                coroutineScope.launch {
                    datastoreRepository.updateDiscoverSectionVisibility(action.section.toDiscoverSection(), action.visible)
                }
            }

            is FontSizeChanged -> {
                coroutineScope.launch {
                    datastoreRepository.saveFontSizePercent(action.percent)
                }
            }

            is PosterWidthSelected -> {
                launchWithAccess({ it.customThemes }) {
                    datastoreRepository.savePosterWidth(action.width.toPosterWidth())
                }
            }

            is LandscapeWidthSelected -> {
                launchWithAccess({ it.customThemes }) {
                    datastoreRepository.saveLandscapeWidth(action.width.toPosterWidth())
                }
            }

            is PosterCornerStyleSelected -> {
                launchWithAccess({ it.customThemes }) {
                    datastoreRepository.savePosterCornerStyle(action.style.toPosterCornerStyle())
                }
            }

            is PosterStyleReset -> {
                launchWithAccess({ it.customThemes }) {
                    datastoreRepository.savePosterWidth(PosterWidth.STANDARD)
                    datastoreRepository.saveLandscapeWidth(PosterWidth.STANDARD)
                    datastoreRepository.savePosterCornerStyle(PosterCornerStyle.SHARP)
                }
            }

            is EpisodeCardStyleSelected -> {
                coroutineScope.launch {
                    datastoreRepository.saveEpisodeCardStyle(action.style.toEpisodeCardStyle())
                }
            }

            is WidgetThemeSelected -> {
                launchWithAccess({ it.widgetTheming }) {
                    datastoreRepository.saveWidgetTheme(action.theme?.toAppTheme())
                }
            }

            is BackupExportClicked -> handleBackupExportClicked()

            is BackupDestinationSelected -> handleBackupDestination(action.location)

            is BackupImportClicked -> handleImportClicked()

            is BackupImportConfirmed -> handleImportConfirmed(syncWithConnectedAccount = false)

            is BackupImportConfirmedWithAccount -> handleImportConfirmed(syncWithConnectedAccount = true)

            is BackupImportCancelled -> _state.update { it.copy(backup = backupLabels) }

            is BackupSourceSelected -> handleBackupSource(action.location)

            is BackupSourceCancelled -> _state.update { it.copy(backup = backupLabels) }

            is BackupSummaryDismissed -> _state.update { it.copy(backup = backupLabels) }

            is BackupDestinationCancelled -> {
                _state.update {
                    it.copy(
                        backup = currentBackup().copy(
                            awaitingDestination = false,
                            choosingAutoBackupLocation = false,
                        ),
                    )
                }
            }

            is AutoBackupToggled -> {
                launchWithAccess({ it.backup }) { datastoreRepository.setAutoBackupEnabled(action.enabled) }
            }

            is AutoBackupScheduleSelected -> {
                launchWithAccess({ it.backup }) { datastoreRepository.saveAutoBackupInterval(action.interval.toAutoBackupInterval()) }
            }

            is AutoBackupLocationClicked -> {
                _state.update {
                    it.copy(
                        backup = currentBackup().copy(
                            awaitingDestination = true,
                            choosingAutoBackupLocation = true,
                        ),
                    )
                }
            }

            is BackupFileNameChanged -> saveBackupFileName(action.name)

            is BackupNowClicked -> handleBackupNow()

            is SettingsMessageShown -> {
                coroutineScope.launch {
                    uiMessageManager.clearMessage(action.id)
                }
            }
        }
    }

    private fun currentBackup(): BackupSettings = _state.value.backup

    private fun saveBackupFolder(location: String): Boolean {
        _state.update {
            it.copy(
                backup = currentBackup().copy(
                    awaitingDestination = false,
                    choosingAutoBackupLocation = false,
                ),
            )
        }
        if (!backupLocationPermissions.persist(location)) {
            logger.warning(TAG, "Cannot keep write access to the chosen backup location")
            coroutineScope.launch {
                uiMessageManager.emitMessage(
                    UiMessage(localizer.getString(StringResourceKey.ErrorBackupLocationUnavailable)),
                )
            }
            return false
        }
        launchWithAccess({ it.backup }) { datastoreRepository.saveBackupFolder(location) }
        return true
    }

    private fun saveBackupFileName(name: String) {
        val fileName = BackupFileName.sanitize(name)
        if (fileName == null) {
            coroutineScope.launch {
                uiMessageManager.emitMessage(
                    UiMessage(localizer.getString(StringResourceKey.ErrorBackupFileNameInvalid)),
                )
            }
            return
        }
        launchWithAccess({ it.backup }) { datastoreRepository.saveBackupFileName(fileName) }
    }

    private fun handleBackupNow() {
        _state.update { it.copy(backup = currentBackup().copy(autoBackup = currentBackup().autoBackup.copy(isBackingUp = true))) }
        coroutineScope.launch {
            val result = backupNowInteractor.executeSync(Unit)
            _state.update { it.copy(backup = currentBackup().copy(autoBackup = currentBackup().autoBackup.copy(isBackingUp = false))) }
            if (result is AutoBackupResult.Failed || result is AutoBackupResult.LocationLost) {
                uiMessageManager.emitMessage(
                    UiMessage(localizer.getString(StringResourceKey.SettingsAutoBackupLastRunFailed)),
                )
            }
        }
    }

    private fun buildAutoBackupSettings(state: AutoBackupState, isBackingUp: Boolean): AutoBackupSettings =
        AutoBackupSettings(
            title = localizer.getString(StringResourceKey.SettingsAutoBackupTitle),
            subtitle = localizer.getString(StringResourceKey.SettingsAutoBackupDescription),
            enabled = state.enabled,
            scheduleTitle = localizer.getString(StringResourceKey.SettingsAutoBackupScheduleTitle),
            scheduleLabel = scheduleLabel(state.interval),
            scheduleOptions = AutoBackupInterval.entries
                .map { interval ->
                    AutoBackupScheduleOption(
                        interval = interval.toSettingsBackupInterval(),
                        label = scheduleLabel(interval),
                        selected = interval == state.interval,
                    )
                }
                .toImmutableList(),
            locationTitle = localizer.getString(StringResourceKey.SettingsAutoBackupLocationTitle),
            locationLabel = state.location?.let { backupLocationPermissions.displayName(it) }
                ?: localizer.getString(StringResourceKey.SettingsAutoBackupLocationNone),
            hasLocation = state.location != null,
            fileNameTitle = localizer.getString(StringResourceKey.SettingsBackupFileNameTitle),
            fileNameMessage = localizer.getString(StringResourceKey.SettingsBackupFileNameMessage),
            fileName = state.fileName,
            fileNameSaveLabel = localizer.getString(StringResourceKey.LabelSave),
            fileNameCancelLabel = localizer.getString(StringResourceKey.LabelCancel),
            lastRunLabel = when (val date = state.lastRunDate) {
                null -> localizer.getString(StringResourceKey.SettingsAutoBackupLastRunNever)
                else -> localizer.getString(StringResourceKey.SettingsAutoBackupLastRun, date)
            },
            failureWarning = when {
                state.lastRunFailed -> localizer.getString(StringResourceKey.SettingsAutoBackupLastRunFailed)
                else -> null
            },
            backupNowTitle = localizer.getString(StringResourceKey.SettingsAutoBackupNowTitle),
            backupNowDescription = localizer.getString(StringResourceKey.SettingsAutoBackupNowDescription),
            isBackingUp = isBackingUp,
        )

    private fun scheduleLabel(interval: AutoBackupInterval): String = localizer.getString(
        when (interval) {
            AutoBackupInterval.DAILY -> StringResourceKey.SettingsAutoBackupScheduleDaily
            AutoBackupInterval.WEEKLY -> StringResourceKey.SettingsAutoBackupScheduleWeekly
            AutoBackupInterval.FORTNIGHTLY -> StringResourceKey.SettingsAutoBackupScheduleFortnightly
            AutoBackupInterval.MONTHLY -> StringResourceKey.SettingsAutoBackupScheduleMonthly
        },
    )

    private fun launchWithAccess(hasAccess: (PremiumAccess) -> Boolean, block: suspend () -> Unit): Job =
        coroutineScope.launch {
            if (hasAccess(observePremiumAccessInteractor.flow.first())) block()
        }

    private fun handleBackupExportClicked() {
        val folder = backupFolder
        if (folder == null) {
            _state.update { it.copy(backup = backupLabels.copy(awaitingDestination = true)) }
            return
        }
        exportTo(folder)
    }

    private fun handleBackupDestination(location: String) {
        val exportWasWaiting = !_state.value.backup.choosingAutoBackupLocation
        if (!saveBackupFolder(location)) return
        if (exportWasWaiting) exportTo(location)
    }

    private fun exportTo(folder: String) {
        coroutineScope.launch {
            exportBackupInteractor(
                ExportBackupInteractor.Params(folder, datastoreRepository.getBackupFileName()),
            )
                .collectStatus(
                    counter = backupExportState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    sourceId = BACKUP_SOURCE_ID,
                    errorToStringMapper = errorToStringMapper,
                    successMessage = localizer.getString(StringResourceKey.SettingsBackupExportSuccess),
                )
        }
    }

    private fun handleImportClicked() {
        _state.update { it.copy(backup = backupLabels.copy(confirm = buildRestoreConfirm())) }
    }

    private fun handleImportConfirmed(syncWithConnectedAccount: Boolean) {
        _state.update {
            it.copy(
                backup = backupLabels.copy(
                    awaitingSource = true,
                    syncWithConnectedAccount = syncWithConnectedAccount,
                ),
            )
        }
    }

    private fun handleBackupSource(location: String) {
        val syncWithConnectedAccount = _state.value.backup.syncWithConnectedAccount
        coroutineScope.launch {
            _state.update { it.copy(backup = backupLabels.copy(isImporting = true)) }
            val params = RestoreBackupInteractor.Params(
                location = location,
                syncWithConnectedAccount = syncWithConnectedAccount,
            )
            when (val result = restoreBackupInteractor.executeSync(params)) {
                is RestoreResult.Restored ->
                    _state.update { it.copy(backup = backupLabels.copy(summary = buildRestoreSummary(result.summary))) }

                is RestoreResult.Failed -> {
                    _state.update { it.copy(backup = backupLabels) }
                    emitRestoreFailure(result)
                }
            }
        }
    }

    private fun emitRestoreFailure(result: RestoreResult.Failed) {
        result.cause?.let { logger.error(TAG, "Backup restore failed: ${it.message}") }
        uiMessageManager.emitMessage(
            UiMessage(
                message = localizer.getString(
                    when (result.reason) {
                        RestoreFailure.SyncInProgress -> StringResourceKey.ErrorBackupSyncInProgress
                        RestoreFailure.VersionTooNew -> StringResourceKey.ErrorBackupVersionTooNew
                        RestoreFailure.ReadFailed -> StringResourceKey.ErrorBackupReadFailed
                        RestoreFailure.SafetyCopyFailed,
                        RestoreFailure.ImportFailed,
                        -> StringResourceKey.ErrorBackupRestoreFailed
                    },
                ),
                sourceId = BACKUP_SOURCE_ID,
            ),
        )
    }

    private fun buildRestoreConfirm(): BackupRestoreConfirmationDialog {
        val title = localizer.getString(StringResourceKey.SettingsBackupRestoreConfirmTitle)
        val cancelLabel = localizer.getString(StringResourceKey.LabelSettingsTraktDialogButtonSecondary)
        val provider = state.value.activeProvider
            ?: return BackupRestoreConfirmationDialog.Local(
                title = title,
                message = localizer.getString(StringResourceKey.SettingsBackupRestoreConfirmMessage),
                cancelLabel = cancelLabel,
                confirmLabel = localizer.getString(StringResourceKey.SettingsBackupRestoreConfirmButton),
            )

        return BackupRestoreConfirmationDialog.Connected(
            title = title,
            message = localizer.getString(
                StringResourceKey.SettingsBackupRestoreConfirmMessageConnected,
                provider.displayName,
            ),
            cancelLabel = cancelLabel,
            accountLabel = localizer.getString(
                StringResourceKey.SettingsBackupRestoreConfirmAccountButton,
                provider.displayName,
            ),
            deviceLabel = localizer.getString(StringResourceKey.SettingsBackupRestoreConfirmDeviceButton),
        )
    }

    private fun buildRestoreSummary(summary: RestoreSummary): BackupRestoreSummary = BackupRestoreSummary(
        title = localizer.getString(StringResourceKey.SettingsBackupRestoreSummaryTitle),
        showsRestored = localizer.getPlural(
            PluralsResourceKey.BackupShowsRestored,
            summary.showCount,
            summary.showCount,
        ),
        episodesRestored = localizer.getPlural(
            PluralsResourceKey.BackupEpisodesRestored,
            summary.episodeCount,
            summary.episodeCount,
        ),
        showsSkipped = summary.skippedShows.takeIf { it.isNotEmpty() }?.let {
            localizer.getPlural(PluralsResourceKey.BackupShowsSkipped, it.size, it.size)
        },
        skippedShows = summary.skippedShows.toImmutableList(),
        rewatchNotice = if (summary.rewatchSessionsKept > 0) {
            localizer.getString(StringResourceKey.SettingsBackupRestoreSummaryRewatch)
        } else {
            null
        },
    )

    private fun handleBackClicked() {
        if (_state.value.currentPage != SettingsPage.ROOT) {
            _state.update { state -> state.copy(currentPage = parentOf(state.currentPage)) }
        } else {
            navigator.navigateBack()
        }
    }

    private fun parentOf(page: SettingsPage): SettingsPage = when (page) {
        SettingsPage.ROOT,
        SettingsPage.APPEARANCE,
        SettingsPage.BEHAVIOR,
        SettingsPage.NOTIFICATIONS,
        SettingsPage.PRIVACY,
        SettingsPage.INFO,
        SettingsPage.LICENSES,
        SettingsPage.ACCOUNT,
        SettingsPage.LAYOUT,
        SettingsPage.BACKUP,
        SettingsPage.WIDGET_APPEARANCE,
        -> SettingsPage.ROOT

        SettingsPage.DISCOVER_SECTIONS,
        SettingsPage.POSTER_STYLE,
        SettingsPage.EPISODE_CARD_STYLE,
        -> SettingsPage.LAYOUT
    }

    private fun toggleLogoutConfirmation() {
        _state.update { state -> state.copy(showLogoutConfirmation = !state.showLogoutConfirmation) }
    }

    private fun resolveSwitchTarget(
        isLoggedIn: Boolean,
        activeProvider: SettingsSyncProvider?,
        accountSwitchEnabled: Boolean,
    ): SettingsSyncProvider? = when {
        !accountSwitchEnabled -> null
        !isLoggedIn -> null
        activeProvider == SettingsSyncProvider.TRAKT -> SettingsSyncProvider.SIMKL
        activeProvider == SettingsSyncProvider.SIMKL -> SettingsSyncProvider.TRAKT
        else -> null
    }

    private fun handleSwitchClicked(target: SettingsSyncProvider) {
        coroutineScope.launch {
            accountSwitchState.addLoader()
            val count = prepareAccountSwitchInteractor()
            accountSwitchState.removeLoader()
            if (count > 0) {
                _state.update {
                    it.copy(
                        showSwitchConfirmation = true,
                        switchUnsavedCount = count,
                        pendingSwitchProvider = target,
                        switchDialogTitle = localizer.getString(
                            StringResourceKey.LabelAccountSwitchDialogTitle,
                            target.displayName,
                        ),
                        switchDialogMessage = localizer.getPlural(PluralsResourceKey.AccountSwitchDialogMessage, count),
                    )
                }
            } else {
                switchSyncProviderSource(target)
            }
        }
    }

    private fun handleConfirmSwitch() {
        val target = _state.value.pendingSwitchProvider ?: return
        _state.update {
            it.copy(
                showSwitchConfirmation = false,
                pendingSwitchProvider = null,
                switchUnsavedCount = 0,
                switchDialogTitle = null,
                switchDialogMessage = null,
            )
        }
        coroutineScope.launch { switchSyncProviderSource(target) }
    }

    private fun dismissSwitchDialog() {
        _state.update {
            it.copy(
                showSwitchConfirmation = false,
                pendingSwitchProvider = null,
                switchUnsavedCount = 0,
                switchDialogTitle = null,
                switchDialogMessage = null,
            )
        }
    }

    private suspend fun switchSyncProviderSource(target: SettingsSyncProvider) {
        connectAndSwitchProviderInteractor(ConnectAndSwitchProviderInteractor.Params(target.toSyncProviderSource()))
            .collectStatus(
                counter = accountSwitchState,
                logger = logger,
                uiMessageManager = uiMessageManager,
                sourceId = ACCOUNT_SWITCH_SOURCE_ID,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.SwitchAccount,
            )
    }

    private fun handleVersionTap() {
        if (state.value.isDebugMenuEnabled) {
            navigator.navigateTo(DebugRoute)
            return
        }
        val newCount = _state.value.hiddenTapCount + 1
        if (newCount >= HIDDEN_TAP_THRESHOLD) {
            coroutineScope.launch { datastoreRepository.setDebugMenuEnabled(true) }
            navigator.navigateTo(DebugRoute)
            _state.update { it.copy(hiddenTapCount = 0) }
        } else {
            _state.update { it.copy(hiddenTapCount = newCount) }
        }
    }

    private fun resolvePageTitle(page: SettingsPage): String = localizer.getString(
        when (page) {
            SettingsPage.ROOT -> StringResourceKey.TitleSettings
            SettingsPage.APPEARANCE -> StringResourceKey.LabelSettingsSectionAppearance
            SettingsPage.BEHAVIOR -> StringResourceKey.LabelSettingsSectionBehavior
            SettingsPage.NOTIFICATIONS -> StringResourceKey.LabelSettingsSectionNotifications
            SettingsPage.PRIVACY -> StringResourceKey.LabelSettingsSectionPrivacy
            SettingsPage.INFO -> StringResourceKey.SettingsTitleInfo
            SettingsPage.LICENSES -> StringResourceKey.LabelSettingsSectionLicenses
            SettingsPage.ACCOUNT -> StringResourceKey.SettingsTitleAccount
            SettingsPage.LAYOUT -> StringResourceKey.SettingsLayoutTitle
            SettingsPage.DISCOVER_SECTIONS -> StringResourceKey.SettingsDiscoverSectionsTitle
            SettingsPage.POSTER_STYLE -> StringResourceKey.SettingsPosterStyleTitle
            SettingsPage.BACKUP -> StringResourceKey.SettingsBackupTitle
            SettingsPage.WIDGET_APPEARANCE -> StringResourceKey.SettingsWidgetTitle
            SettingsPage.EPISODE_CARD_STYLE -> StringResourceKey.SettingsEpisodeCardStyleTitle
        },
    )

    private fun buildDiscoverSectionToggles(hidden: Set<DiscoverSection>): ImmutableList<DiscoverSectionToggle> =
        DiscoverSection.entries.map { section ->
            DiscoverSectionToggle(
                section = section.toSettingsDiscoverSection(),
                label = localizer.getString(discoverSectionLabelKey(section)),
                visible = section !in hidden,
            )
        }.toImmutableList()

    private fun discoverSectionLabelKey(section: DiscoverSection): StringResourceKey = when (section) {
        DiscoverSection.START_WATCHING -> StringResourceKey.LabelStartWatching
        DiscoverSection.TRENDING_TODAY -> StringResourceKey.LabelDiscoverTrendingToday
        DiscoverSection.UPCOMING -> StringResourceKey.LabelDiscoverUpcoming
        DiscoverSection.POPULAR -> StringResourceKey.LabelDiscoverPopular
        DiscoverSection.TOP_RATED -> StringResourceKey.LabelDiscoverTopRated
    }

    private fun connectedDescription(provider: SettingsSyncProvider): String = localizer.getString(
        when (provider) {
            SettingsSyncProvider.TRAKT -> StringResourceKey.LabelSettingsTraktConnectedDescription
            SettingsSyncProvider.SIMKL -> StringResourceKey.LabelSettingsSimklConnectedDescription
        },
    )

    private fun buildRootGroups(): ImmutableList<SettingsCategoryGroup> =
        buildList {
            add(
                SettingsCategoryGroup(
                    label = localizer.getString(StringResourceKey.LabelSettingsGroupAccount),
                    items = persistentListOf(
                        SettingsCategoryItem(
                            page = SettingsPage.ACCOUNT,
                            title = localizer.getString(StringResourceKey.SettingsTitleAccount),
                            summary = localizer.getString(StringResourceKey.LabelSettingsAccountDescription),
                        ),
                    ),
                ),
            )
            add(
                SettingsCategoryGroup(
                    label = localizer.getString(StringResourceKey.LabelSettingsGroupGeneral),
                    items = persistentListOf(
                        SettingsCategoryItem(
                            page = SettingsPage.APPEARANCE,
                            title = localizer.getString(StringResourceKey.LabelSettingsSectionAppearance),
                            summary = localizer.getString(StringResourceKey.LabelSettingsAppearanceDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.LAYOUT,
                            title = localizer.getString(StringResourceKey.SettingsLayoutTitle),
                            summary = localizer.getString(StringResourceKey.SettingsLayoutDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.BEHAVIOR,
                            title = localizer.getString(StringResourceKey.LabelSettingsSectionBehavior),
                            summary = localizer.getString(StringResourceKey.LabelSettingsBehaviorDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.NOTIFICATIONS,
                            title = localizer.getString(StringResourceKey.LabelSettingsSectionNotifications),
                            summary = localizer.getString(StringResourceKey.LabelSettingsNotificationsDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.PRIVACY,
                            title = localizer.getString(StringResourceKey.LabelSettingsSectionPrivacy),
                            summary = localizer.getString(StringResourceKey.LabelSettingsPrivacyDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.WIDGET_APPEARANCE,
                            title = localizer.getString(StringResourceKey.SettingsWidgetTitle),
                            summary = localizer.getString(StringResourceKey.SettingsWidgetDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.BACKUP,
                            title = localizer.getString(StringResourceKey.SettingsBackupTitle),
                            summary = localizer.getString(StringResourceKey.SettingsBackupDescription),
                        ),
                    ),
                ),
            )
            add(
                SettingsCategoryGroup(
                    label = localizer.getString(StringResourceKey.SettingsAboutSectionTitle),
                    items = persistentListOf(
                        SettingsCategoryItem(
                            page = SettingsPage.INFO,
                            title = localizer.getString(StringResourceKey.SettingsTitleInfo),
                            summary = localizer.getString(StringResourceKey.LabelSettingsInfoDescription),
                        ),
                        SettingsCategoryItem(
                            page = SettingsPage.LICENSES,
                            title = localizer.getString(StringResourceKey.LabelSettingsSectionLicenses),
                            summary = localizer.getString(StringResourceKey.LabelSettingsLicensesDescription),
                        ),
                    ),
                ),
            )
        }.toImmutableList()

    private companion object {
        private const val HIDDEN_TAP_THRESHOLD = 6
        private const val TAG = "SettingsPresenter"
        private const val BACKUP_SOURCE_ID = "BackupExport"
        private const val ACCOUNT_SWITCH_SOURCE_ID = "AccountSwitch"
        private val OAUTH_TIMEOUT = 2.minutes
    }
}

private class PendingSettingsState(
    val state: SettingsState,
    val layout: LayoutPreferences,
    val autoBackup: AutoBackupState,
)
