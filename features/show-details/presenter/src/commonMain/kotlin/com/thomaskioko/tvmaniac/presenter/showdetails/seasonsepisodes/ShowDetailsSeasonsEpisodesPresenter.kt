package com.thomaskioko.tvmaniac.presenter.showdetails.seasonsepisodes

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.core.view.launchUpdating
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.SeasonSortOrder
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MARKED_ROW_DURATION
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveShowWatchProgressInteractor
import com.thomaskioko.tvmaniac.domain.episode.SyncShowEpisodeWatchesInteractor
import com.thomaskioko.tvmaniac.domain.episode.holdWhileMarked
import com.thomaskioko.tvmaniac.domain.showdetails.FetchSeasonsEpisodesInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveContinueTrackingInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveSeasonsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ContinueTrackingEpisodeModel
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowDetailsCardStyle
import com.thomaskioko.tvmaniac.presenter.showdetails.toContinueTrackingModels
import com.thomaskioko.tvmaniac.presenter.showdetails.toScrollIndex
import com.thomaskioko.tvmaniac.presenter.showdetails.toSeasonModels
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.scope.ShowDetailsChildScope
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@ChildPresenter(scope = ShowDetailsChildScope::class, parentScope = ShowDetailsRoute::class)
@AssistedInject
public class ShowDetailsSeasonsEpisodesPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val showId: Long,
    @Assisted private val forceRefresh: Boolean,
    observeSeasonsInteractor: ObserveSeasonsInteractor,
    observeShowWatchProgressInteractor: ObserveShowWatchProgressInteractor,
    observeContinueTrackingInteractor: ObserveContinueTrackingInteractor,
    private val fetchSeasonsEpisodesInteractor: FetchSeasonsEpisodesInteractor,
    private val syncShowEpisodeWatchesInteractor: SyncShowEpisodeWatchesInteractor,
    private val markEpisodeUnwatchedInteractor: MarkEpisodeUnwatchedInteractor,
    private val navigator: Navigator,
    private val accountManager: AccountManager,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    private val datastoreRepository: DatastoreRepository,
    private val localizer: Localizer,
    private val dateTimeProvider: DateTimeProvider,
    episodeMarkEvents: EpisodeMarkEvents,
    episodeTrackingFactory: EpisodeTrackingFactory,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val episodeActionLoadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val cardStyleLock = Mutex()
    private val _state = MutableStateFlow(
        ShowDetailsSeasonsEpisodesState(cardStyleLabel = localizer.getString(StringResourceKey.CdToggleListStyle)),
    )
    private val updatingEpisodeIdsState = MutableStateFlow(persistentSetOf<Long>())
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)

    init {
        observeSeasonsInteractor(showId)
        observeShowWatchProgressInteractor(showId)
        observeContinueTrackingInteractor(showId)
        fetchSeasonsEpisodes(forceRefresh = forceRefresh)
        observeAuthState()
    }

    public val state: StateFlow<ShowDetailsSeasonsEpisodesState> = combine(
        observeSeasonsInteractor.flow,
        observeShowWatchProgressInteractor.flow,
        observeContinueTrackingInteractor.flow.holdWhileMarked(
            episodeMarkEvents = episodeMarkEvents,
            duration = { datastoreRepository.observeEpisodeCardStyle().first().markedDuration },
            episodeIds = { episodes -> episodes.map { it.id } },
            isMarkShown = { episodes, markedId -> episodes.none { it.id == markedId && !it.isWatched } },
        ),
        uiMessageManager.message,
        _state,
        loadingState.observable,
        updatingEpisodeIdsState,
        episodeActionLoadingState.observable,
        datastoreRepository.observeSeasonSortOrder(),
        episodeTracking.updatingEpisodeIds,
        datastoreRepository.observeEpisodeCardStyle(),
    ) { seasons, progress, continueTracking, message, currentState, isRefreshing, unwatchingIds, isUnwatching, sortOrder, markingIds, cardStyle ->
        val seasonModels = seasons.toSeasonModels().let {
            if (sortOrder == SeasonSortOrder.NEWEST_FIRST) it.reversed().toImmutableList() else it
        }
        currentState.copy(
            seasonsList = seasonModels,
            numberOfSeasons = seasons.size,
            watchedEpisodesCount = progress.watchedCount,
            totalEpisodesCount = progress.totalCount,
            watchProgress = progress.progressPercentage,
            continueTrackingEpisodes = continueTracking.list
                .toContinueTrackingModels(
                    showId = showId,
                    markedEpisodeIds = continueTracking.markedEpisodeIds,
                    showWatchedLabel = cardStyle == EpisodeCardStyle.COMPACT,
                    localizer = localizer,
                    dateTimeProvider = dateTimeProvider,
                )
                .map { it.withMenuItems() }
                .toImmutableList(),
            continueTrackingScrollIndex = continueTracking.markedEpisodeIds.lastOrNull()
                ?.let { markedId -> continueTracking.list.indexOfFirst { it.id == markedId } }
                ?: continueTracking.list.toScrollIndex(),
            isRefreshing = isRefreshing,
            updatingEpisodeIds = (unwatchingIds + markingIds).toImmutableSet(),
            isUpdating = isUnwatching || markingIds.isNotEmpty(),
            message = message,
            cardStyle = cardStyle.toShowDetailsCardStyle(),
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = _state.value,
    )

    public val stateValue: Value<ShowDetailsSeasonsEpisodesState> = state.asValue(coroutineScope)

    public fun dispatch(action: ShowDetailsSeasonsEpisodesAction) {
        when (action) {
            is ShowDetailsSeasonClicked -> {
                _state.update { it.copy(selectedSeasonIndex = action.params.selectedSeasonIndex) }
                navigator.navigateTo(
                    SeasonDetailsRoute(
                        SeasonDetailsUiParam(
                            showId = action.params.showId,
                            seasonId = action.params.seasonId,
                            seasonNumber = action.params.seasonNumber,
                        ),
                    ),
                )
            }

            is ContinueTrackingEpisodeClicked -> {
                if (isMarkPending(action.episodeId)) return
                navigator.navigateTo(EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = action.episodeId)))
            }

            is ShowDetailsMarkEpisodeWatched ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckClicked)

            is ShowDetailsEpisodeWatchedLongPressed ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckHeld)

            is ShowDetailsSeasonsEpisodesAction.EpisodeMenuItemClicked ->
                rowTarget(action.episodeId)?.let { episodeTracking.onMenuItemClicked(it, action.item) }

            ShowDetailsCardStyleToggled -> coroutineScope.launch {
                cardStyleLock.withLock {
                    datastoreRepository.saveEpisodeCardStyle(datastoreRepository.observeEpisodeCardStyle().first().next)
                }
            }

            is ShowDetailsMarkEpisodeUnwatched -> {
                if (isMarkPending(action.episodeId)) return
                coroutineScope.launchUpdating(
                    id = action.episodeId,
                    updatingIds = updatingEpisodeIdsState,
                    counter = episodeActionLoadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.MarkUnwatched,
                ) {
                    markEpisodeUnwatchedInteractor(
                        MarkEpisodeUnwatchedParams(
                            showId = action.showId,
                            episodeId = action.episodeId,
                        ),
                    )
                }
            }
        }
    }

    public fun refresh() {
        fetchSeasonsEpisodes(forceRefresh = true)
    }

    public fun clearMessage(id: Long, shown: UiMessage?) {
        uiMessageManager.clearMessagesLike(id, shown)
    }

    private fun episodeTarget(showId: Long, episodeId: Long, seasonNumber: Long, episodeNumber: Long): EpisodeTrackingTarget? =
        rowTarget(episodeId)?.copy(showId = showId, seasonNumber = seasonNumber, episodeNumber = episodeNumber)

    private fun rowTarget(episodeId: Long): EpisodeTrackingTarget? =
        state.value.continueTrackingEpisodes.firstOrNull { it.episodeId == episodeId && !it.isMarkPending }?.trackingTarget()

    private fun isMarkPending(episodeId: Long): Boolean =
        state.value.continueTrackingEpisodes.any { it.episodeId == episodeId && it.isMarkPending }

    private fun ContinueTrackingEpisodeModel.withMenuItems(): ContinueTrackingEpisodeModel =
        if (isMarkPending) this else copy(menuItems = episodeTracking.menuItems(trackingTarget()))

    private fun ContinueTrackingEpisodeModel.trackingTarget(): EpisodeTrackingTarget = EpisodeTrackingTarget(
        showId = showId,
        seasonId = seasonId,
        episodeId = episodeId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        isWatched = isWatched,
        hasAired = hasAired,
        isShowFollowed = true,
        canOpenSeason = true,
        canOpenShow = false,
    )

    private fun EpisodeCardStyle.toShowDetailsCardStyle(): ShowDetailsCardStyle = when (this) {
        EpisodeCardStyle.DETAILED -> ShowDetailsCardStyle.Detailed
        EpisodeCardStyle.COMPACT -> ShowDetailsCardStyle.Compact
        EpisodeCardStyle.POSTER -> ShowDetailsCardStyle.Poster
    }

    private val EpisodeCardStyle.markedDuration: Duration
        get() = if (this == EpisodeCardStyle.COMPACT) MARKED_ROW_DURATION else MARKED_CARD_DURATION

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.awaitStoredLogins()
            accountManager.isConnected
                .drop(1)
                .distinctUntilChanged()
                .filter { it }
                .collect { syncWatchStatus(forceRefresh = true) }
        }
    }

    private fun fetchSeasonsEpisodes(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            loadingState.addLoader()
            try {
                accountManager.awaitStoredLogins()
                fetchSeasonsEpisodesInteractor(FetchSeasonsEpisodesInteractor.Param(showId, forceRefresh))
                    .collectStatus(
                        counter = loadingState,
                        logger = logger,
                        uiMessageManager = uiMessageManager,
                        sourceId = "Seasons & Episodes",
                        errorToStringMapper = errorToStringMapper,
                        errorAction = ErrorAction.LoadShowDetails,
                    )
            } finally {
                loadingState.removeLoader()
            }
        }
    }

    private fun syncWatchStatus(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            syncShowEpisodeWatchesInteractor(SyncShowEpisodeWatchesInteractor.Param(showId, forceRefresh))
                .collectStatus(
                    counter = loadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    sourceId = "Watch status",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShowDetails,
                )
        }
    }

    private companion object {
        private val MARKED_CARD_DURATION = 500.milliseconds
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(showId: Long, forceRefresh: Boolean): ShowDetailsSeasonsEpisodesPresenter
    }
}
