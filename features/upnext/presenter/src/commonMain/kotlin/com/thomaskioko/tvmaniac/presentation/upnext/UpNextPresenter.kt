package com.thomaskioko.tvmaniac.presentation.upnext

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.SyncContinueWatchingInteractor
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.MARKED_ROW_DURATION
import com.thomaskioko.tvmaniac.domain.episode.holdWhileMarked
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextEpisodeUiModel
import com.thomaskioko.tvmaniac.presentation.upnext.model.UpNextSortOrder
import com.thomaskioko.tvmaniac.presentation.upnext.model.toUpNextSortOption
import com.thomaskioko.tvmaniac.presentation.upnext.model.toUpNextSortOrder
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.UpNextRoute
import com.thomaskioko.tvmaniac.progress.nav.scope.ProgressChildScope
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.syncstate.api.SyncObserver
import com.thomaskioko.tvmaniac.upnext.api.UpNextRepository
import com.thomaskioko.tvmaniac.upnext.api.model.UpNextEpisode
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@ChildPresenter(scope = ProgressChildScope::class, parentScope = ProgressRoot::class)
@NavDestination(
    route = UpNextRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@Inject
public class UpNextPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val syncContinueWatchingInteractor: SyncContinueWatchingInteractor,
    private val upNextRepository: UpNextRepository,
    private val unfollowShowInteractor: UnfollowShowInteractor,
    private val accountManager: AccountManager,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    private val localizer: Localizer,
    episodeMarkEvents: EpisodeMarkEvents,
    syncObserver: SyncObserver,
    observeUpNextInteractor: ObserveUpNextInteractor,
    episodeTrackingFactory: EpisodeTrackingFactory,
) : ComponentContext by componentContext, ProgressPage {

    private val coroutineScope = coroutineScope()

    private val uiMessageManager = UiMessageManager()
    private val loadingState = ObservableLoadingCounter()
    private val refreshingState = ObservableLoadingCounter()
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)

    init {
        observeAuthState()
    }

    public val state: StateFlow<UpNextState> = combine(
        observeUpNextInteractor.flow
            .holdWhileMarked(
                events = episodeMarkEvents.events,
                duration = MARKED_ROW_DURATION,
                savingEpisodeIds = episodeTracking.updatingEpisodeIds,
                episodeIds = { result -> result.episodes.map { it.episodeId } },
                viewKey = { it.sortOption },
            )
            .map { (result, markedEpisodeIds) ->
                UpNextContent(
                    sortOrder = result.sortOption.toUpNextSortOrder(),
                    episodes = result.episodes
                        .map { it.toUiModel().withWatchedLabel(markedEpisodeIds).withMenuItems() }
                        .toImmutableList(),
                )
            },
        uiMessageManager.message,
        refreshingState.observable,
        loadingState.observable,
        episodeTracking.updatingEpisodeIds,
        syncObserver.isSyncing,
    ) { content, message, isRefreshing, isLoading, updatingEpisodeIds, isSyncing ->
        UpNextState(
            isLoading = isLoading,
            isSyncing = isSyncing,
            isRefreshing = isRefreshing,
            sortOption = content.sortOrder,
            episodes = content.episodes,
            updatingEpisodeIds = updatingEpisodeIds,
            isUpdating = updatingEpisodeIds.isNotEmpty(),
            message = message,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = UpNextState(),
    )

    override val showLoadingIndicator: Flow<Boolean> = state.map { it.isLoading || it.isSyncing }

    public val stateValue: Value<UpNextState> = state.asValue(coroutineScope)

    public fun dispatch(action: UpNextAction) {
        when (action) {
            is UpNextShowClicked -> navigateToSeasonFromEpisode(action.showId)
            is UpNextAction.EpisodeMenuItemClicked ->
                rowTarget(action.episodeId)?.let { episodeTracking.onMenuItemClicked(it, action.item) }
            is MarkWatched ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckClicked)
            is MarkWatchedLongPressed ->
                episodeTarget(action.showId, action.episodeId, action.seasonNumber, action.episodeNumber)
                    ?.let(episodeTracking::onCheckHeld)
            is UpNextChangeSortOption -> changeSortOption(action.sortOption)
            is RefreshUpNext -> refreshUpNext(isUserInitiated = true)
            is UpNextBackClicked -> navigator.navigateBack()
            is UpNextMessageShown -> clearMessage(action.id)
            is OpenShow -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            is OpenSeason -> navigator.navigateTo(
                SeasonDetailsRoute(
                    SeasonDetailsUiParam(
                        showId = action.showId,
                        seasonId = action.seasonId,
                        seasonNumber = action.seasonNumber,
                    ),
                ),
            )
            is UnfollowShow -> unfollowShow(action.showId)
        }
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .distinctUntilChanged()
                .filter { it }
                .collect { refreshUpNext(isUserInitiated = false) }
        }
    }

    /**
     * Suspends until the refresh finishes so a caller can hold a progress indicator open for it.
     * The work runs in the presenter's own scope, so leaving the screen part way through cancels
     * the wait rather than the sync.
     */
    public suspend fun refresh() {
        refreshUpNext(isUserInitiated = true).join()
    }

    private fun refreshUpNext(isUserInitiated: Boolean = false): Job {
        val counter = if (isUserInitiated) refreshingState else loadingState
        return coroutineScope.launch {
            syncContinueWatchingInteractor(SyncContinueWatchingInteractor.Param(forceRefresh = isUserInitiated))
                .collectStatus(counter, logger, uiMessageManager, "Up Next", errorToStringMapper, errorAction = ErrorAction.RefreshUpNext)
        }
    }

    private fun episodeTarget(showId: Long, episodeId: Long, seasonNumber: Long, episodeNumber: Long): EpisodeTrackingTarget? =
        rowTarget(episodeId)?.copy(showId = showId, seasonNumber = seasonNumber, episodeNumber = episodeNumber)

    private fun rowTarget(episodeId: Long): EpisodeTrackingTarget? =
        state.value.episodes.firstOrNull { it.episodeId == episodeId }?.trackingTarget()

    private fun UpNextEpisodeUiModel.withWatchedLabel(markedEpisodeIds: Set<Long>): UpNextEpisodeUiModel =
        if (episodeId in markedEpisodeIds) copy(watchedLabel = watchedLabel(formattedEpisodeNumber, episodeName)) else this

    private fun watchedLabel(episodeCode: String, episodeName: String?): String =
        if (episodeName.isNullOrBlank()) {
            localizer.getString(StringResourceKey.LabelEpisodeWatchedWithoutName, episodeCode)
        } else {
            localizer.getString(StringResourceKey.LabelEpisodeWatched, episodeCode, episodeName)
        }

    private fun UpNextEpisodeUiModel.withMenuItems(): UpNextEpisodeUiModel =
        copy(menuItems = trackingTarget()?.let(episodeTracking::menuItems) ?: persistentListOf())

    private fun UpNextEpisodeUiModel.trackingTarget(): EpisodeTrackingTarget? {
        if (watchedLabel != null) return null
        return EpisodeTrackingTarget(
            showId = showId,
            seasonId = seasonId ?: return null,
            episodeId = episodeId ?: return null,
            seasonNumber = seasonNumber ?: return null,
            episodeNumber = episodeNumber ?: return null,
            isWatched = false,
            hasAired = true,
            isShowFollowed = true,
            canOpenSeason = true,
            canOpenShow = true,
        )
    }

    private fun changeSortOption(sortOrder: UpNextSortOrder) {
        coroutineScope.launch {
            upNextRepository.saveUpNextSortOption(sortOrder.toUpNextSortOption().name)
        }
    }

    private fun navigateToSeasonFromEpisode(showId: Long) {
        val episode = state.value.episodes.firstOrNull { it.showId == showId }
        if (episode?.seasonId != null && episode.seasonNumber != null) {
            navigator.navigateTo(
                SeasonDetailsRoute(
                    SeasonDetailsUiParam(
                        showId = showId,
                        seasonId = episode.seasonId,
                        seasonNumber = episode.seasonNumber,
                    ),
                ),
            )
        }
    }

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
}

private data class UpNextContent(
    val sortOrder: UpNextSortOrder,
    val episodes: ImmutableList<UpNextEpisodeUiModel>,
)

private fun UpNextEpisode.toUiModel(): UpNextEpisodeUiModel {
    val season = seasonNumber.toString().padStart(2, '0')
    val episode = episodeNumber.toString().padStart(2, '0')
    return UpNextEpisodeUiModel(
        showId = showId,
        showName = showName,
        imageUrl = stillPath ?: showPoster,
        showStatus = showStatus,
        showYear = showYear,
        episodeId = episodeId,
        episodeName = episodeName,
        seasonId = seasonId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        runtime = runtime,
        overview = overview,
        firstAired = firstAired,
        seasonCount = seasonCount,
        episodeCount = episodeCount,
        watchedCount = watchedCount,
        totalCount = totalCount,
        formattedEpisodeNumber = "S${season}E$episode",
        remainingEpisodes = totalCount - watchedCount,
        formattedRuntime = runtime?.let { "${it}m" },
        rating = rating,
        voteCount = voteCount,
    )
}
