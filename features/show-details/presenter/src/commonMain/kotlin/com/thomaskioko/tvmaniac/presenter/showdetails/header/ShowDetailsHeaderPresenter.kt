package com.thomaskioko.tvmaniac.presenter.showdetails.header

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.root.nav.NotificationRationale
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.core.view.onEachStatus
import com.thomaskioko.tvmaniac.data.ratings.api.RatingEntityType
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodesToMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.lists.ObserveListsForShowInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.ScheduleEpisodeNotificationsInteractor
import com.thomaskioko.tvmaniac.domain.notifications.interactor.SyncCalendarInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveCommunityRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.RefreshCommunityRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveRewatchStatusInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.StartRewatchSessionInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.FollowShowInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ShowDetailsInteractor
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.presenter.showdetails.toHeaderState
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.scope.ShowDetailsChildScope
import com.thomaskioko.tvmaniac.showlist.nav.ShowListParam
import com.thomaskioko.tvmaniac.showlist.nav.ShowListRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@ChildPresenter(scope = ShowDetailsChildScope::class, parentScope = ShowDetailsRoute::class)
@AssistedInject
public class ShowDetailsHeaderPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val showId: Long,
    @Assisted private val forceRefresh: Boolean,
    private val navigator: Navigator,
    private val notificationRationale: NotificationRationale,
    private val followShowInteractor: FollowShowInteractor,
    private val unfollowShowInteractor: UnfollowShowInteractor,
    private val showDetailsInteractor: ShowDetailsInteractor,
    private val refreshCommunityRatingInteractor: RefreshCommunityRatingInteractor,
    private val observableShowDetailsInteractor: ObservableShowDetailsInteractor,
    observeRatingInteractor: ObserveRatingInteractor,
    observeCommunityRatingInteractor: ObserveCommunityRatingInteractor,
    observeListsForShowInteractor: ObserveListsForShowInteractor,
    observeRewatchStatusInteractor: ObserveRewatchStatusInteractor,
    observeEpisodesToMarkCountInteractor: ObserveEpisodesToMarkCountInteractor,
    private val startRewatchSessionInteractor: StartRewatchSessionInteractor,
    private val markWatchedAtInteractor: MarkWatchedAtInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val datastoreRepository: DatastoreRepository,
    private val syncCalendarInteractor: SyncCalendarInteractor,
    private val scheduleEpisodeNotificationsInteractor: ScheduleEpisodeNotificationsInteractor,
    private val notificationManager: NotificationManager,
    private val accountManager: AccountManager,
    private val localizer: Localizer,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val followLoadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val endedDetailsRequests = MutableStateFlow(0)
    private val isArtworkUnavailable = MutableStateFlow(false)
    private val _state = MutableStateFlow(ShowDetailsHeaderState())

    init {
        observableShowDetailsInteractor(showId)
        observeRatingInteractor(ObserveRatingInteractor.Param(RatingEntityType.SHOW, showId))
        observeCommunityRatingInteractor(showId)
        observeListsForShowInteractor(showId)
        observeRewatchStatusInteractor(showId)
        observeEpisodesToMarkCountInteractor(showId)

        fetchShowDetails(forceRefresh = forceRefresh)
        refreshCommunityRating(forceRefresh = forceRefresh)
        observeAuthState()
        observeEndedDetailsRequests()
    }

    public val state: StateFlow<ShowDetailsHeaderState> = combine(
        observableShowDetailsInteractor.flow,
        observeRatingInteractor.flow,
        observeCommunityRatingInteractor.flow,
        observeListsForShowInteractor.flow,
        observeRewatchStatusInteractor.flow,
        observeEpisodesToMarkCountInteractor.flow,
        datastoreRepository.observeMultiplePlaysEnabled(),
        loadingState.observable,
        uiMessageManager.message,
        isArtworkUnavailable,
        _state,
    ) { details, userRating, communityRating, lists, rewatchStatus, episodesToMarkCount,
        multiplePlaysEnabled, isRefreshing, message, artworkUnavailable, current,
        ->
        val isInList = lists.any { it.isShowInList }
        val unwatchedEpisodeCount = episodesToMarkCount.toInt()
        details.toHeaderState(localizer, artworkUnavailable).copy(
            communityRating = communityRating?.rating,
            communityVotes = communityRating?.votes,
            userRating = userRating,
            isRefreshing = isRefreshing,
            message = message,
            isInList = isInList,
            listActionLabel = localizer.getString(
                if (isInList) StringResourceKey.BtnInList else StringResourceKey.BtnAddToList,
            ),
            rewatchCount = rewatchStatus.finishedCount,
            canWatchAgain = multiplePlaysEnabled && details.isInLibrary && rewatchStatus.openSession == null,
            canMarkShowWatched = details.isInLibrary && rewatchStatus.openSession == null && unwatchedEpisodeCount > 0,
            unwatchedEpisodeCount = unwatchedEpisodeCount,
            markShowWatchedLabel = localizer.getString(StringResourceKey.LabelMarkShowWatched),
            markShowWatchedTitle = localizer.getString(StringResourceKey.LabelMarkShowWatchedConfirmTitle),
            markShowWatchedMessage = localizer.getPlural(
                PluralsResourceKey.DialogMessageMarkShowWatched,
                unwatchedEpisodeCount,
                unwatchedEpisodeCount,
            ),
            showMoreSheet = current.showMoreSheet,
            showWatchAgainConfirmation = current.showWatchAgainConfirmation,
            showMarkShowWatchedConfirmation = current.showMarkShowWatchedConfirmation,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShowDetailsHeaderState(),
    )

    public val stateValue: Value<ShowDetailsHeaderState> = state.asValue(coroutineScope)

    public fun dispatch(action: ShowDetailsHeaderAction) {
        when (action) {
            is ShowDetailsFollowClicked -> onFollowClicked(action.isInLibrary)
            ShowDetailsOpenShowList -> navigator.navigateTo(ShowListRoute(ShowListParam(showId = showId)))
            ShowRatingClicked -> navigator.navigateTo(
                RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.SHOW, id = showId)),
            )
            ShowDetailsMoreClicked -> _state.update { it.copy(showMoreSheet = true) }
            ShowDetailsMoreDismissed -> _state.update { it.copy(showMoreSheet = false) }
            WatchAgainClicked -> _state.update {
                it.copy(showMoreSheet = false, showWatchAgainConfirmation = true)
            }
            WatchAgainDismissed -> _state.update { it.copy(showWatchAgainConfirmation = false) }
            WatchAgainConfirmed -> onWatchAgainConfirmed()
            MarkShowWatchedClicked -> _state.update {
                it.copy(showMoreSheet = false, showMarkShowWatchedConfirmation = true)
            }
            MarkShowWatchedDismissed -> _state.update { it.copy(showMarkShowWatchedConfirmation = false) }
            MarkShowWatchedConfirmed -> onMarkShowWatchedConfirmed()
        }
    }

    public fun refresh() {
        fetchShowDetails(forceRefresh = true)
        refreshCommunityRating(forceRefresh = true)
    }

    public fun clearMessage(id: Long, shown: UiMessage?) {
        uiMessageManager.clearMessagesLike(id, shown)
    }

    private fun onFollowClicked(isInLibrary: Boolean) {
        coroutineScope.launch {
            if (isInLibrary) {
                unfollowShowInteractor.executeSync(showId)
                notificationManager.cancelNotificationsForShow(showId)
            } else {
                withContext(NonCancellable) {
                    followShowInteractor(FollowShowInteractor.Param(showId = showId))
                        .collectStatus(
                            counter = followLoadingState,
                            logger = logger,
                            uiMessageManager = uiMessageManager,
                            errorToStringMapper = errorToStringMapper,
                            errorAction = ErrorAction.UpdateLibrary,
                        )

                    syncCalendarInteractor(SyncCalendarInteractor.Params(forceRefresh = true))
                        .collectStatus(
                            counter = followLoadingState,
                            logger = logger,
                            uiMessageManager = uiMessageManager,
                            errorToStringMapper = errorToStringMapper,
                            errorAction = ErrorAction.LoadCalendar,
                        )

                    scheduleEpisodeNotificationsInteractor(ScheduleEpisodeNotificationsInteractor.Params())
                        .collectStatus(
                            counter = followLoadingState,
                            logger = logger,
                            uiMessageManager = uiMessageManager,
                            errorToStringMapper = errorToStringMapper,
                            errorAction = ErrorAction.ChangeNotifications,
                        )
                }

                notificationRationale.showIfNeeded()
            }
        }
    }

    private fun refreshCommunityRating(forceRefresh: Boolean) {
        coroutineScope.launch {
            refreshCommunityRatingInteractor(
                RefreshCommunityRatingInteractor.Param(showId = showId, forceRefresh = forceRefresh),
            ).collectStatus(
                counter = loadingState,
                logger = logger,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.LoadShowDetails,
            )
        }
    }

    private fun fetchShowDetails(forceRefresh: Boolean = false) {
        coroutineScope.launch {
            showDetailsInteractor(ShowDetailsInteractor.Param(showId, forceRefresh))
                .onEachStatus(
                    counter = loadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    sourceId = "Show Details",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShowDetails,
                )
                .filterNot { it == InvokeStarted }
                .collect { endedDetailsRequests.update { it + 1 } }
        }
    }

    private fun observeEndedDetailsRequests() {
        coroutineScope.launch {
            endedDetailsRequests
                .filter { it > 0 }
                .flatMapLatest { observableShowDetailsInteractor.flow.take(1) }
                .filterNot { it.isArtworkChecked }
                .collect { isArtworkUnavailable.value = true }
        }
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .drop(1)
                .distinctUntilChanged()
                .filter { it }
                .collect {
                    fetchShowDetails(forceRefresh = true)
                }
        }
    }

    private fun onWatchAgainConfirmed() {
        _state.update { it.copy(showWatchAgainConfirmation = false) }
        coroutineScope.launch {
            startRewatchSessionInteractor(StartRewatchSessionInteractor.Param(showId = showId))
                .collectStatus(
                    counter = loadingState,
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.StartRewatch,
                )
        }
    }

    private fun onMarkShowWatchedConfirmed() {
        _state.update { it.copy(showMarkShowWatchedConfirmation = false) }
        coroutineScope.launch {
            if (shouldShowDatePickerInteractor()) {
                navigator.navigateTo(
                    WatchDateSelectionRoute(
                        WatchDateSelectionParam(
                            target = WatchDateSelectionTarget.SHOW,
                            showId = showId,
                        ),
                    ),
                )
            } else {
                markWatchedAtInteractor(MarkWatchedAtParams(target = WatchedDateTarget.SHOW, showId = showId))
                    .collectStatus(
                        counter = loadingState,
                        logger = logger,
                        uiMessageManager = uiMessageManager,
                        errorToStringMapper = errorToStringMapper,
                        errorAction = ErrorAction.MarkWatched,
                    )
            }
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(showId: Long, forceRefresh: Boolean): ShowDetailsHeaderPresenter
    }
}
