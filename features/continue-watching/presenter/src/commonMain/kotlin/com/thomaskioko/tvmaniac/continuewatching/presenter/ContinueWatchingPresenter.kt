package com.thomaskioko.tvmaniac.continuewatching.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.continuewatching.presenter.model.UpNextEpisodeItem
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextSectionsInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveWatchlistSectionsInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.SyncContinueWatchingInteractor
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MARKED_ROW_DURATION
import com.thomaskioko.tvmaniac.domain.episode.holdWhileMarked
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.flags.ContinueWatchingNitroFlagQualifier
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsPage
import com.thomaskioko.tvmaniac.myshows.nav.MyShowsRoot
import com.thomaskioko.tvmaniac.myshows.nav.scope.MyShowsChildScope
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.watchlistprefs.api.WatchlistPrefsRepository
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@ChildPresenter(scope = MyShowsChildScope::class, parentScope = MyShowsRoot::class)
@Inject
public class ContinueWatchingPresenter internal constructor(
    @ContinueWatchingNitroFlagQualifier
    nitroFlag: FeatureFlag<Boolean>,
    syncObserver: SyncObserver,
    repository: WatchlistPrefsRepository,
    subscriptionManager: SubscriptionManager,
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val unfollowShowInteractor: UnfollowShowInteractor,
    private val observeWatchlistSectionsInteractor: ObserveWatchlistSectionsInteractor,
    private val observeUpNextSectionsInteractor: ObserveUpNextSectionsInteractor,
    private val syncContinueWatchingInteractor: SyncContinueWatchingInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val mapper: ContinueWatchingMapper,
    private val logger: Logger,
    private val accountManager: AccountManager,
    episodeMarkEvents: EpisodeMarkEvents,
    episodeTrackingFactory: EpisodeTrackingFactory,
) : ComponentContext by componentContext, MyShowsPage {

    private val watchlistLoadingState = ObservableLoadingCounter()
    private val userRefreshState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val coroutineScope = coroutineScope()
    private val queryFlow = MutableStateFlow("")
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)

    // TODO:: This is an experiment. Move to repository
    private val nitroEnabled: StateFlow<Boolean> = nitroFlag
        .observe()
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    private val resolvedListStyle = kotlinx.coroutines.flow.combine(
        repository.observeListStyle(),
        subscriptionManager.observeAccess(SubscriptionFeature.ListViewTypes),
    ) { listStyle, hasAccess ->
        if (hasAccess) listStyle else listStyle.freeFallback
    }.map { it.toPresenter() }

    init {
        observeWatchlistSectionsInteractor(queryFlow.value)
        observeUpNextSectionsInteractor(queryFlow.value)
        observeAuthState()
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .distinctUntilChanged()
                .filter { it }
                .collect { syncWatchlist(forceRefresh = false) }
        }
    }

    public val state: StateFlow<ContinueWatchingState> = combine(
        episodeTracking.updatingEpisodeIds,
        userRefreshState.observable,
        observeWatchlistSectionsInteractor.flow,
        kotlinx.coroutines.flow.combine(queryFlow, observeUpNextSectionsInteractor.flow, ::Pair)
            .holdWhileMarked(
                events = episodeMarkEvents.events,
                duration = MARKED_ROW_DURATION,
                savingEpisodeIds = episodeTracking.updatingEpisodeIds,
                episodeIds = { (_, sections) -> (sections.watchNext + sections.stale).map { it.episodeId } },
                viewKey = { (query, _) -> query },
            ),
        resolvedListStyle,
        repository.observeSortOption(),
        uiMessageManager.message,
        queryFlow,
        syncObserver.isSyncing,
        watchlistLoadingState.observable,
    ) { updatingEpisodeIds, isUserRefreshing, watchlistSections, upNext, listStyle, sortOption, message, query, isSyncing, isLoading ->
        val sectionedItems = mapper.toSectionedItems(watchlistSections, sortOption)
        val sectionedEpisodes = mapper.toSectionedEpisodes(upNext.list.second, sortOption)
        ContinueWatchingState(
            query = query,
            listStyle = listStyle,
            isLoading = isLoading,
            isRefreshing = isUserRefreshing,
            isSyncing = isSyncing,
            labels = mapper.resolveLabels(query),
            watchNextItems = sectionedItems.watchNext,
            staleItems = sectionedItems.stale,
            watchNextEpisodes = sectionedEpisodes.watchNext.withRowState(upNext.markedEpisodeIds),
            staleEpisodes = sectionedEpisodes.stale.withRowState(upNext.markedEpisodeIds),
            message = message,
            updatingEpisodeIds = updatingEpisodeIds,
            isUpdating = updatingEpisodeIds.isNotEmpty(),
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = ContinueWatchingState(),
    )

    override val showRefreshIndicator: Flow<Boolean> = state.map { it.showRefreshIndicator }

    public val stateValue: Value<ContinueWatchingState> = state.asValue(coroutineScope)

    public fun dispatch(action: ContinueWatchingAction) {
        when (action) {
            is ContinueWatchingAction.EpisodeMenuItemClicked ->
                rowTarget(action.episodeId)?.let { episodeTracking.onMenuItemClicked(it, action.item) }
            is ContinueWatchingShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            is ContinueWatchingMessageShown -> clearMessage(action.id)
            is ContinueWatchingEpisodeClicked -> navigator.navigateTo(EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = action.episodeId)))
            is ShowTitleClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            is MarkUpNextEpisodeWatched ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckClicked)
            is MarkUpNextEpisodeWatchedLongPressed ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckHeld)
            is UnfollowShowFromUpNext -> unfollowShow(action.showId)
            is OpenSeasonFromUpNext -> navigator.navigateTo(
                SeasonDetailsRoute(
                    SeasonDetailsUiParam(
                        showId = action.showId,
                        seasonId = action.seasonId,
                        seasonNumber = action.seasonNumber,
                    ),
                ),
            )

            is RefreshContinueWatching -> syncWatchlist(action.forceRefresh)
        }
    }

    private fun episodeTarget(showId: Long, episodeId: Long, seasonNumber: Long, episodeNumber: Long): EpisodeTrackingTarget? =
        rowTarget(episodeId)?.copy(showId = showId, seasonNumber = seasonNumber, episodeNumber = episodeNumber)

    private fun rowTarget(episodeId: Long): EpisodeTrackingTarget? {
        val rows = state.value.watchNextEpisodes + state.value.staleEpisodes
        return rows.firstOrNull { it.episodeId == episodeId && it.watchedLabel == null }?.trackingTarget()
    }

    private fun ImmutableList<UpNextEpisodeItem>.withRowState(markedEpisodeIds: Set<Long>): ImmutableList<UpNextEpisodeItem> =
        map { row ->
            if (row.episodeId in markedEpisodeIds) {
                row.copy(watchedLabel = mapper.watchedLabel(row))
            } else {
                row.copy(menuItems = episodeTracking.menuItems(row.trackingTarget()))
            }
        }.toImmutableList()

    private fun UpNextEpisodeItem.trackingTarget(): EpisodeTrackingTarget = EpisodeTrackingTarget(
        showId = showId,
        seasonId = seasonId,
        episodeId = episodeId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        isWatched = false,
        hasAired = true,
        isShowFollowed = true,
        canOpenSeason = true,
        canOpenShow = true,
    )

    private fun unfollowShow(showId: Long) {
        coroutineScope.launch {
            unfollowShowInteractor.executeSync(showId)
        }
    }

    private fun clearMessage(id: Long) {
        coroutineScope.launch {
            uiMessageManager.clearMessage(id)
        }
    }

    override fun onQueryChanged(query: String) {
        queryFlow.value = query
        observeWatchlistSectionsInteractor(query)
        observeUpNextSectionsInteractor(query)
    }

    /**
     * Suspends until the refresh finishes so a caller can hold a progress indicator open for it.
     * The work runs in the presenter's own scope, so leaving the screen part way through cancels
     * the wait rather than the sync.
     */
    public suspend fun refresh() {
        syncWatchlist(forceRefresh = true).join()
    }

    private fun syncWatchlist(forceRefresh: Boolean = false): Job = coroutineScope.launch {
        val counter = if (forceRefresh) userRefreshState else watchlistLoadingState
        syncContinueWatchingInteractor(
            SyncContinueWatchingInteractor.Param(
                forceRefresh = forceRefresh,
                useNitro = nitroEnabled.value,
            ),
        )
            .collectStatus(
                counter = counter,
                logger = logger,
                uiMessageManager = uiMessageManager,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.RefreshContinueWatching,
            )
    }
}
