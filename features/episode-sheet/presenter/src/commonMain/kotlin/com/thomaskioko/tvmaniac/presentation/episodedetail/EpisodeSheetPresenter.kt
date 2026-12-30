package com.thomaskioko.tvmaniac.presentation.episodedetail

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStatus
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.data.ratings.api.RatingEntityType
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedParams
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveEpisodeRewatchesInteractor
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@NavDestination(
    route = EpisodeSheetRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class EpisodeSheetPresenter internal constructor(
    @Assisted private val param: EpisodeSheetParam,
    componentContext: ComponentContext,
    observeEpisodeByIdInteractor: ObserveEpisodeByIdInteractor,
    observeRatingInteractor: ObserveRatingInteractor,
    private val observeEpisodeRewatchesInteractor: ObserveEpisodeRewatchesInteractor,
    private val navigator: Navigator,
    private val markEpisodeUnwatchedInteractor: MarkEpisodeUnwatchedInteractor,
    private val markWatchedAtInteractor: MarkWatchedAtInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val shouldPromptForRatingInteractor: ShouldPromptForRatingInteractor,
    private val datastoreRepository: DatastoreRepository,
    private val unfollowShowInteractor: UnfollowShowInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val localizer: Localizer,
    private val logger: Logger,
    private val appScopeLauncher: AppScopeLauncher,
) {

    private val coroutineScope = componentContext.coroutineScope()
    private val uiMessageManager = UiMessageManager()
    private val actionLoadingState = ObservableLoadingCounter()
    private val showRemoveWatchConfirmation = MutableStateFlow(false)
    private val currentEpisode = MutableStateFlow<EpisodeById?>(null)
    private val isWriting = MutableStateFlow(false)

    public val state: StateFlow<EpisodeDetailSheetState> = combine(
        observeEpisodeByIdInteractor.flow,
        uiMessageManager.message,
        actionLoadingState.observable,
        observeRatingInteractor.flow,
        observeEpisodeRewatchesInteractor.flow,
        datastoreRepository.observeMultiplePlaysEnabled(),
        showRemoveWatchConfirmation,
    ) { episode, message, isTogglingWatched, userRating, rewatches, multiplePlaysEnabled, confirmRemoval ->
        currentEpisode.value = episode
        val current = episode?.toState(
            localizer = localizer,
            multiplePlaysEnabled = multiplePlaysEnabled,
            rewatches = rewatches,
        ) ?: EpisodeDetailSheetState(isLoading = true)
        current.copy(
            message = message,
            isTogglingWatched = isTogglingWatched,
            userRating = userRating,
            removeWatchConfirmation = if (confirmRemoval) {
                removeWatchConfirmation(current.episodeTitle, localizer)
            } else {
                null
            },
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EpisodeDetailSheetState(),
    )

    public val stateValue: Value<EpisodeDetailSheetState> = state.asValue(coroutineScope)

    init {
        observeEpisodeByIdInteractor(param.episodeId)
        observeRatingInteractor(ObserveRatingInteractor.Param(RatingEntityType.EPISODE, param.episodeId))
        observeEpisodeRewatchesInteractor(param.episodeId)
    }

    public fun dispatch(action: EpisodeSheetAction) {
        when (action) {
            is EpisodeSheetAction.MarkWatched -> markWatched()
            is EpisodeSheetAction.MarkUnwatched -> showRemoveWatchConfirmation.value = true
            is EpisodeSheetAction.RemoveWatchDismissed -> showRemoveWatchConfirmation.value = false
            is EpisodeSheetAction.RemoveWatchConfirmed -> {
                showRemoveWatchConfirmation.value = false
                markUnwatched()
            }
            is EpisodeSheetAction.OpenShow -> openShow()
            is EpisodeSheetAction.OpenSeason -> openSeason()
            is EpisodeSheetAction.Unfollow -> unfollowShow()
            is EpisodeSheetAction.Dismiss -> navigator.dismissOverlay()
            is EpisodeSheetAction.MessageShown -> clearMessage(action.id)
            is EpisodeSheetAction.RatingClicked -> navigator.navigateTo(
                RatingSheetRoute(
                    RatingSheetParam(
                        ratingType = RatingSheetType.EPISODE,
                        id = param.episodeId,
                    ),
                ),
            )
        }
    }

    private fun markWatched() {
        val episode = currentEpisode.value ?: return
        coroutineScope.launch {
            if (shouldShowDatePickerInteractor()) {
                navigator.navigateTo(
                    WatchDateSelectionRoute(
                        WatchDateSelectionParam(
                            target = WatchDateSelectionTarget.EPISODE,
                            showId = episode.show_id.id,
                            episodeId = episode.episode_id.id,
                            seasonNumber = episode.season_number,
                            episodeNumber = episode.episode_number,
                            intent = if (episode.is_watched == 0L) {
                                WatchDateSelectionIntent.MARK
                            } else {
                                WatchDateSelectionIntent.WATCH_AGAIN
                            },
                        ),
                    ),
                )
            } else {
                markWatchedNow(episode)
            }
        }
    }

    private fun markWatchedNow(episode: EpisodeById) {
        if (!isWriting.compareAndSet(expect = false, update = true)) return
        val wasWatched = episode.is_watched != 0L
        appScopeLauncher.launch(TAG) {
            val isMarked = markWatchedAtInteractor(
                MarkWatchedAtParams(
                    target = WatchedDateTarget.EPISODE,
                    showId = episode.show_id.id,
                    episodeId = episode.episode_id.id,
                    seasonNumber = episode.season_number,
                    episodeNumber = episode.episode_number,
                ),
            ).succeeds(ErrorAction.MarkWatched)
            if (isMarked) {
                coroutineScope.launch {
                    navigator.dismissOverlay()
                    if (!wasWatched) {
                        val shouldPrompt = shouldPromptForRatingInteractor(
                            ShouldPromptForRatingInteractor.Param(showId = episode.show_id.id, episodeId = episode.episode_id.id),
                        )
                        if (shouldPrompt) {
                            navigator.navigateTo(
                                RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = episode.episode_id.id)),
                            )
                        }
                    }
                }
            }
        }.invokeOnCompletion { isWriting.value = false }
    }

    private fun markUnwatched() {
        val episode = currentEpisode.value ?: return
        if (!isWriting.compareAndSet(expect = false, update = true)) return
        appScopeLauncher.launch(TAG) {
            val isUnwatched = markEpisodeUnwatchedInteractor(
                MarkEpisodeUnwatchedParams(
                    showId = episode.show_id.id,
                    episodeId = episode.episode_id.id,
                ),
            ).succeeds(ErrorAction.MarkUnwatched)
            if (isUnwatched) coroutineScope.launch { navigator.dismissOverlay() }
        }.invokeOnCompletion { isWriting.value = false }
    }

    private fun openShow() {
        val episode = currentEpisode.value ?: return
        navigator.dismissOverlay()
        navigator.pushToFront(ShowDetailsRoute(ShowDetailsParam(showId = episode.show_id.id)))
    }

    private fun openSeason() {
        val episode = currentEpisode.value ?: return
        navigator.dismissOverlay()
        navigator.navigateTo(
            SeasonDetailsRoute(
                SeasonDetailsUiParam(
                    showId = episode.show_id.id,
                    seasonId = episode.season_id.id,
                    seasonNumber = episode.season_number,
                ),
            ),
        )
    }

    private fun unfollowShow() {
        val episode = currentEpisode.value ?: return
        if (!isWriting.compareAndSet(expect = false, update = true)) return
        appScopeLauncher.launch(TAG) {
            val isUnfollowed = unfollowShowInteractor(episode.show_id.id).succeeds(ErrorAction.UpdateLibrary)
            if (isUnfollowed) coroutineScope.launch { navigator.dismissOverlay() }
        }.invokeOnCompletion { isWriting.value = false }
    }

    private suspend fun Flow<InvokeStatus>.succeeds(errorAction: ErrorAction): Boolean {
        var isSuccess = true
        onEach { if (it is InvokeError) isSuccess = false }
            .collectStatus(
                counter = actionLoadingState,
                logger = logger,
                uiMessageManager = uiMessageManager,
                errorToStringMapper = errorToStringMapper,
                errorAction = errorAction,
            )
        return isSuccess
    }

    private fun clearMessage(id: Long) {
        coroutineScope.launch {
            uiMessageManager.clearMessage(id)
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: EpisodeSheetParam): EpisodeSheetPresenter
    }

    private companion object {
        private const val TAG = "EpisodeSheetPresenter"
    }
}
