package com.thomaskioko.tvmaniac.profile.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.AuthManager
import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.data.library.model.LibraryItem
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveCompletedShowsInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveWatchlistPreviewInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.model.WatchlistShowInfo
import com.thomaskioko.tvmaniac.domain.favorites.ObserveFavoritesInteractor
import com.thomaskioko.tvmaniac.domain.favorites.SyncFavoritesInteractor
import com.thomaskioko.tvmaniac.domain.library.ObserveLibraryInteractor
import com.thomaskioko.tvmaniac.domain.lists.ObserveUserListsInteractor
import com.thomaskioko.tvmaniac.domain.recentlywatched.ObserveRecentlyWatchedInteractor
import com.thomaskioko.tvmaniac.domain.user.ObserveUserProfileInteractor
import com.thomaskioko.tvmaniac.domain.user.UpdateUserProfileData
import com.thomaskioko.tvmaniac.domain.user.model.UserProfile
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.api.model.RecentlyWatchedEpisode
import com.thomaskioko.tvmaniac.favorites.api.FavoriteShow
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.SimklLoginFlagQualifier
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.lists.api.UserListEntity
import com.thomaskioko.tvmaniac.lists.nav.ListDetailRoute
import com.thomaskioko.tvmaniac.lists.nav.ListsRoute
import com.thomaskioko.tvmaniac.lists.nav.model.ListDetailParam
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.profile.nav.ProfileRoot
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.EpisodeClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.ListClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.LoginClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.MessageShown
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.RefreshProfile
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.SettingsClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.ShowClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.StatisticsClicked
import com.thomaskioko.tvmaniac.profile.presenter.ProfileAction.ViewListsClicked
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileAuthProvider
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileInfo
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileLabels
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileListItem
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileRecentItem
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileShowItem
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileState
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileStats
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileSyncProvider
import com.thomaskioko.tvmaniac.profile.presenter.model.SectionState
import com.thomaskioko.tvmaniac.settings.nav.SettingsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.statistics.nav.StatisticsRoute
import com.thomaskioko.tvmaniac.upnext.api.model.CompletedShow
import com.thomaskioko.tvmaniac.upnext.api.model.UpNextEpisode
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject
@NavDestination(
    route = ProfileRoot::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.TAB_ROOT,
)
public class ProfilePresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val localizer: Localizer,
    private val authManagers: Map<SyncProviderSource, AuthManager>,
    @SimklLoginFlagQualifier private val simklLoginFlag: FeatureFlag<Boolean>,
    private val accountManager: AccountManager,
    private val updateUserProfileData: UpdateUserProfileData,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    private val syncFavoritesInteractor: SyncFavoritesInteractor,
    observeUserProfileInteractor: ObserveUserProfileInteractor,
    observeUserListsInteractor: ObserveUserListsInteractor,
    observeUpNextInteractor: ObserveUpNextInteractor,
    observeCompletedShowsInteractor: ObserveCompletedShowsInteractor,
    observeRecentlyWatchedInteractor: ObserveRecentlyWatchedInteractor,
    observeLibraryInteractor: ObserveLibraryInteractor,
    observeWatchlistPreviewInteractor: ObserveWatchlistPreviewInteractor,
    observeFavoritesInteractor: ObserveFavoritesInteractor,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val profileLoadingState = ObservableLoadingCounter()
    private val favoritesSyncState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val _isAuthenticating = MutableStateFlow(false)

    init {
        observeUserProfileInteractor(Unit)
        observeUserListsInteractor(Unit)
        observeCompletedShowsInteractor(ObserveCompletedShowsInteractor.Param())
        observeRecentlyWatchedInteractor(ObserveRecentlyWatchedInteractor.Param())
        observeLibraryInteractor(ObserveLibraryInteractor.Params(followedOnly = true))
        observeWatchlistPreviewInteractor(ObserveWatchlistPreviewInteractor.Param())
        observeFavoritesInteractor(Unit)
        fetchUserData()
        syncFavorites()
        observeAuthState()
        observeAuthError()
    }

    private val sectionsFlow: Flow<ProfileSections> = combine(
        observeUserListsInteractor.flow.toSectionState { lists ->
            lists.filter { it.itemCount > 0 }.map { it.toListItem(localizer) }.toImmutableList()
        },
        observeUpNextInteractor.flow.map { it.episodes }.toSectionState { episodes ->
            episodes.take(PREVIEW_LIMIT).map { it.toShowItem() }.toImmutableList()
        },
        observeCompletedShowsInteractor.flow.toSectionState { shows ->
            shows.map { it.toShowItem() }.toImmutableList()
        },
        observeRecentlyWatchedInteractor.flow.toSectionState { episodes ->
            episodes.map { it.toRecentItem() }.toImmutableList()
        },
        observeLibraryInteractor.flow.toSectionState { items ->
            items.take(PREVIEW_LIMIT).map { it.toShowItem() }.toImmutableList()
        },
        observeWatchlistPreviewInteractor.flow.toSectionState { shows ->
            shows.map { it.toShowItem() }.toImmutableList()
        },
        observeFavoritesInteractor.flow.toSectionState { shows ->
            shows.map { it.toShowItem() }.toImmutableList()
        },
    ) { userLists, inProgress, completed, recentlyWatched, library, watchlist, favorites ->
        ProfileSections(
            userLists = userLists,
            inProgress = inProgress,
            completed = completed,
            recentlyWatched = recentlyWatched,
            library = library,
            watchlist = watchlist,
            favorites = favorites,
        )
    }

    public val state: StateFlow<ProfileState> = combine(
        observeUserProfileInteractor.flow,
        accountManager.isConnected,
        accountManager.activeProvider.map { it?.toProfileSyncProvider() },
        accountManager.authError,
        profileLoadingState.observable,
        uiMessageManager.message,
        sectionsFlow,
        simklLoginFlag.observe().map { authProviderOptions(it) },
        _isAuthenticating,
    ) { userProfile, isConnected, activeProvider, authError, isLoading, uiMessage, sections, authProviders, isAuthenticating ->
        val errorMessage = authError?.toUiMessage(localizer) ?: uiMessage
        // TODO:: Remove hardcoded provider
        val statsExpected = activeProvider == ProfileSyncProvider.Trakt || activeProvider == ProfileSyncProvider.Simkl
        val profile = userProfile?.toPresentation(statsExpected = statsExpected)
        val displayName = profile?.fullName ?: profile?.username ?: ""

        ProfileState(
            userProfile = profile,
            isLoading = isLoading,
            isAuthenticating = isAuthenticating,
            errorMessage = errorMessage,
            authenticated = isConnected,
            activeProvider = activeProvider,
            authProviders = authProviders,
            userLists = sections.userLists,
            inProgress = sections.inProgress,
            completed = sections.completed,
            recentlyWatched = sections.recentlyWatched,
            library = sections.library,
            watchlist = sections.watchlist,
            favorites = sections.favorites,
            labels = buildLabels(displayName),
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = ProfileState.DEFAULT_STATE,
    )

    public val stateValue: Value<ProfileState> = state.asValue(coroutineScope)

    public fun dispatch(action: ProfileAction) {
        when (action) {
            is LoginClicked -> {
                _isAuthenticating.value = true
                coroutineScope.launch {
                    accountManager.setAuthError(null)
                    authManagers[action.provider.toSyncProviderSource()]?.launchWebView()
                }
            }
            SettingsClicked -> navigator.navigateTo(SettingsRoute)
            StatisticsClicked -> navigator.navigateTo(StatisticsRoute)
            ViewListsClicked -> navigator.navigateTo(ListsRoute)
            is ListClicked -> navigator.navigateTo(ListDetailRoute(ListDetailParam(listId = action.listId, name = action.name)))
            RefreshProfile -> {
                fetchUserData(forceRefresh = true)
                syncFavorites(forceRefresh = true)
            }
            is ShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            is EpisodeClicked -> navigator.navigateTo(
                action.episodeId?.let { EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = it)) }
                    ?: ShowDetailsRoute(ShowDetailsParam(showId = action.showId)),
            )
            is MessageShown -> {
                clearMessage(action.id)
                coroutineScope.launch { accountManager.setAuthError(null) }
            }
        }
    }

    private fun fetchUserData(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            updateUserProfileData(UpdateUserProfileData.Params(forceRefresh = forceRefresh))
                .collectStatus(
                    counter = profileLoadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadProfile,
                )
        }
    }

    private fun syncFavorites(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            syncFavoritesInteractor(SyncFavoritesInteractor.Param(forceRefresh = forceRefresh))
                .collectStatus(favoritesSyncState, logger)
        }
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .drop(1)
                .filter { it }
                .collect {
                    _isAuthenticating.value = false
                    fetchUserData(forceRefresh = true)
                    syncFavorites(forceRefresh = true)
                }
        }
    }

    private fun observeAuthError() {
        coroutineScope.launch {
            accountManager.authError
                .filterNotNull()
                .collect { _isAuthenticating.value = false }
        }
    }

    private fun clearMessage(id: Long) {
        coroutineScope.launch {
            uiMessageManager.clearMessage(id)
        }
    }

    private fun buildLabels(displayName: String): ProfileLabels = ProfileLabels(
        title = localizer.getString(StringResourceKey.ProfileTitle),
        settingsContentDescription = localizer.getString(StringResourceKey.CdSettings),
        profilePictureContentDescription = localizer.getString(StringResourceKey.CdProfilePic, displayName),
        editButton = localizer.getString(StringResourceKey.ProfileEditButton),
        statsTitle = localizer.getString(StringResourceKey.ProfileStatsTitle),
        episodesWatched = localizer.getString(StringResourceKey.ProfileEpisodesWatched),
        showsWatched = localizer.getString(StringResourceKey.ProfileShowsWatched),
        watchTime = localizer.getString(StringResourceKey.ProfileWatchTime),
        monthsShort = localizer.getString(StringResourceKey.ProfileTimeMonthsShort),
        daysShort = localizer.getString(StringResourceKey.ProfileTimeDaysShort),
        hoursShort = localizer.getString(StringResourceKey.ProfileTimeHoursShort),
        lists = localizer.getString(StringResourceKey.ProfileLists),
        viewButton = localizer.getString(StringResourceKey.ProfileViewButton),
        userListsTitle = localizer.getString(StringResourceKey.LabelWatchlistYourLists),
        progressTitle = localizer.getString(StringResourceKey.ProfileProgressTitle),
        completedFilter = localizer.getString(StringResourceKey.ProfileFilterCompleted),
        inProgressFilter = localizer.getString(StringResourceKey.ProfileFilterInProgress),
        progressEmpty = localizer.getString(StringResourceKey.ProfileProgressEmpty),
        recentlyWatchedTitle = localizer.getString(StringResourceKey.ProfileRecentlyWatchedTitle),
        favoritesTitle = localizer.getString(StringResourceKey.ProfileFavoritesTitle),
        viewAllButton = localizer.getString(StringResourceKey.StrMore),
        retry = localizer.getString(StringResourceKey.GenericRetry),
        unauthenticatedTitle = localizer.getString(StringResourceKey.ProfileUnauthenticatedTitle),
        authTitle = localizer.getString(StringResourceKey.LabelSettingsTraktAuthentication),
        authDescription = localizer.getString(StringResourceKey.LabelSettingsAccountSyncDescription),
        featureDiscoverTitle = localizer.getString(StringResourceKey.ProfileFeatureDiscoverTitle),
        featureDiscoverDescription = localizer.getString(StringResourceKey.ProfileFeatureDiscoverDescription),
        featureTrackTitle = localizer.getString(StringResourceKey.ProfileFeatureTrackTitle),
        featureTrackDescription = localizer.getString(StringResourceKey.ProfileFeatureTrackDescription),
        featureManageTitle = localizer.getString(StringResourceKey.ProfileFeatureManageTitle),
        featureManageDescription = localizer.getString(StringResourceKey.ProfileFeatureManageDescription),
        featureMoreTitle = localizer.getString(StringResourceKey.ProfileFeatureMoreTitle),
        featureMoreDescription = localizer.getString(StringResourceKey.ProfileFeatureMoreDescription),
    )

    private fun <S, R> Flow<List<S>>.toSectionState(
        transform: (List<S>) -> ImmutableList<R>,
    ): Flow<SectionState<R>> = map { items ->
        val mapped = transform(items)
        if (mapped.isEmpty()) SectionState.Empty else SectionState.Content(mapped)
    }.catch { error ->
        logger.error(LOG_TAG, "Profile section failed", error, mapOf(CrashReportKeys.SOURCE to PROFILE_SOURCE_ID))
        emit(SectionState.Error(UiMessage(errorToStringMapper.mapError(error, ErrorAction.LoadProfile))))
    }

    private fun authProviderOptions(simklEnabled: Boolean): ImmutableList<ProfileAuthProvider> =
        buildList {
            add(providerOption(SyncProviderSource.TRAKT))
            if (simklEnabled) add(providerOption(SyncProviderSource.SIMKL))
        }.map { it.toProfileAuthProvider() }.toImmutableList()

    private fun providerOption(provider: SyncProviderSource): AuthProviderOption = AuthProviderOption(
        provider = provider,
        label = localizer.getString(StringResourceKey.LabelAuthContinueWith, provider.displayName),
    )

    private companion object {
        private const val PREVIEW_LIMIT = 20
    }
}

private data class ProfileSections(
    val userLists: SectionState<ProfileListItem>,
    val inProgress: SectionState<ProfileShowItem>,
    val completed: SectionState<ProfileShowItem>,
    val recentlyWatched: SectionState<ProfileRecentItem>,
    val library: SectionState<ProfileShowItem>,
    val watchlist: SectionState<ProfileShowItem>,
    val favorites: SectionState<ProfileShowItem>,
)

private fun UserListEntity.toListItem(localizer: Localizer): ProfileListItem = ProfileListItem(
    id = id,
    name = name,
    itemCount = itemCount.toInt(),
    itemCountLabel = localizer.getPlural(
        key = PluralsResourceKey.ShowCount,
        quantity = itemCount.toInt(),
        itemCount.toInt(),
    ),
    posterUrls = posterPaths.toImmutableList(),
)

private fun UpNextEpisode.toShowItem(): ProfileShowItem = ProfileShowItem(
    showId = showId,
    tmdbId = showId,
    title = showName,
    posterUrl = showPoster,
)

private fun CompletedShow.toShowItem(): ProfileShowItem = ProfileShowItem(
    showId = showId,
    tmdbId = showId,
    title = showName.orEmpty(),
    posterUrl = showPoster,
)

private fun LibraryItem.toShowItem(): ProfileShowItem = ProfileShowItem(
    showId = showId,
    tmdbId = tmdbId,
    title = title,
    posterUrl = posterPath,
)

private fun WatchlistShowInfo.toShowItem(): ProfileShowItem = ProfileShowItem(
    showId = showId,
    tmdbId = tmdbId,
    title = title.orEmpty(),
    posterUrl = posterImageUrl,
)

private fun FavoriteShow.toShowItem(): ProfileShowItem = ProfileShowItem(
    showId = showId,
    tmdbId = tmdbId,
    title = title,
    posterUrl = posterPath,
)

private fun RecentlyWatchedEpisode.toRecentItem(): ProfileRecentItem = ProfileRecentItem(
    showId = showId,
    tmdbId = showId,
    title = showTitle,
    posterUrl = posterPath,
    episodeLabel = "S${seasonNumber}E$episodeNumber",
    episodeId = episodeId,
)

private fun UserProfile.toPresentation(statsExpected: Boolean): ProfileInfo =
    ProfileInfo(
        slug = slug,
        username = username,
        fullName = fullName,
        avatarUrl = avatarUrl,
        stats = if (statsLoaded) {
            val breakdown = stats.userWatchTime
            ProfileStats(
                showsWatched = stats.showsWatchedLabel,
                episodesWatched = stats.episodesWatchedLabel,
                years = breakdown.years,
                months = breakdown.months,
                days = breakdown.remainingDays,
                hours = breakdown.hours,
                minutes = breakdown.minutes,
            )
        } else {
            null
        },
        backgroundUrl = backgroundUrl,
        awaitingStats = statsExpected && !statsLoaded,
    )

private fun AuthError.toUiMessage(localizer: Localizer): UiMessage? = when (this) {
    AuthError.OAuthFailed, AuthError.TokenExchangeFailed -> UiMessage(localizer.getString(StringResourceKey.ErrorLoginFailed))
    AuthError.OAuthCancelled -> null
    AuthError.TokenExpired -> UiMessage(localizer.getString(StringResourceKey.ErrorAuthFailed))
    AuthError.NetworkError -> UiMessage(localizer.getString(StringResourceKey.ErrorNetwork))
    AuthError.NoBrowserAvailable -> UiMessage(localizer.getString(StringResourceKey.ErrorLoginNoBrowser))
    AuthError.Unknown -> UiMessage(localizer.getString(StringResourceKey.ErrorGeneric))
}

private const val LOG_TAG = "ProfilePresenter"
private const val PROFILE_SOURCE_ID = "Profile"
