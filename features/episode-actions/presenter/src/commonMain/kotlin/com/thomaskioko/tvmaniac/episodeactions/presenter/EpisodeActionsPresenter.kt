package com.thomaskioko.tvmaniac.episodeactions.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.launchUpdating
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedParams
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

private const val LOG_TAG = "EpisodeActions"

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ChildPresenter(scope = EpisodeActionsScope::class, parentScope = ActivityScope::class)
@AssistedInject
public class EpisodeActionsPresenter(
    componentContext: ComponentContext,
    @Assisted private val uiMessageManager: UiMessageManager,
    private val navigator: Navigator,
    private val markEpisodeWatchedInteractor: MarkEpisodeWatchedInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val shouldPromptForRatingInteractor: ShouldPromptForRatingInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val updatingEpisodeIdsState = MutableStateFlow(persistentSetOf<Long>())

    public val updatingEpisodeIds: StateFlow<ImmutableSet<Long>> = updatingEpisodeIdsState.asStateFlow()

    public val message: Flow<UiMessage?> = uiMessageManager.message

    public fun onCheckClicked(target: EpisodeActionTarget) {
        coroutineScope.launch {
            if (shouldShowDatePickerInteractor()) openDateSheet(target, isEdit = false) else markWatched(target)
        }
    }

    public fun onCheckHeld(target: EpisodeActionTarget) {
        openDateSheet(target, isEdit = true)
    }

    private fun markWatched(target: EpisodeActionTarget) {
        coroutineScope.launchUpdating(
            id = target.episodeId,
            updatingIds = updatingEpisodeIdsState,
            counter = loadingState,
            logger = logger,
            uiMessageManager = uiMessageManager,
            sourceId = LOG_TAG,
            errorToStringMapper = errorToStringMapper,
            errorAction = ErrorAction.MarkWatched,
        ) {
            markEpisodeWatchedInteractor(
                MarkEpisodeWatchedParams(
                    showId = target.showId,
                    episodeId = target.episodeId,
                    seasonNumber = target.seasonNumber,
                    episodeNumber = target.episodeNumber,
                ),
            ).onEach { status -> if (status == InvokeSuccess) promptForRating(target) }
        }
    }

    private fun openDateSheet(target: EpisodeActionTarget, isEdit: Boolean) {
        navigator.navigateTo(
            WatchDateSelectionRoute(
                WatchDateSelectionParam(
                    target = WatchDateSelectionTarget.EPISODE,
                    showId = target.showId,
                    episodeId = target.episodeId,
                    seasonNumber = target.seasonNumber,
                    episodeNumber = target.episodeNumber,
                    isEdit = isEdit,
                ),
            ),
        )
    }

    private suspend fun promptForRating(target: EpisodeActionTarget) {
        val shouldPrompt = shouldPromptForRatingInteractor(
            ShouldPromptForRatingInteractor.Param(showId = target.showId, episodeId = target.episodeId),
        )
        if (shouldPrompt) {
            navigator.navigateTo(RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = target.episodeId)))
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(uiMessageManager: UiMessageManager): EpisodeActionsPresenter
    }
}
