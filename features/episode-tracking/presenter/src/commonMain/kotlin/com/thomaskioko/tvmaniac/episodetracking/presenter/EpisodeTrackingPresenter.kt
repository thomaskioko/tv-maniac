package com.thomaskioko.tvmaniac.episodetracking.presenter

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStatus
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.launchUpdating
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedParams
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTracking
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

private const val LOG_TAG = "EpisodeTracking"

@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
@ChildPresenter(scope = EpisodeTrackingScope::class, parentScope = ActivityScope::class)
@AssistedInject
public class EpisodeTrackingPresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val uiMessageManager: UiMessageManager,
    private val navigator: Navigator,
    private val markEpisodeWatchedInteractor: MarkEpisodeWatchedInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val shouldPromptForRatingInteractor: ShouldPromptForRatingInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : EpisodeTracking,
    ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val updatingEpisodeIdsState = MutableStateFlow(persistentSetOf<Long>())

    override val updatingEpisodeIds: StateFlow<ImmutableSet<Long>> = updatingEpisodeIdsState.asStateFlow()

    override val message: Flow<UiMessage?> = uiMessageManager.message

    override fun onCheckClicked(target: EpisodeTrackingTarget) {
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
            flow {
                if (shouldShowDatePickerInteractor()) {
                    openDateSheet(target, isEdit = false)
                } else {
                    emitAll(markWatched(target))
                }
            }
                .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
                .onEach { status -> if (status == InvokeSuccess) promptForRating(target) }
        }
    }

    override fun onCheckHeld(target: EpisodeTrackingTarget) {
        openDateSheet(target, isEdit = true)
    }

    private fun markWatched(target: EpisodeTrackingTarget): Flow<InvokeStatus> =
        markEpisodeWatchedInteractor(
            MarkEpisodeWatchedParams(
                showId = target.showId,
                episodeId = target.episodeId,
                seasonNumber = target.seasonNumber,
                episodeNumber = target.episodeNumber,
            ),
        )

    private fun openDateSheet(target: EpisodeTrackingTarget, isEdit: Boolean) {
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

    private suspend fun promptForRating(target: EpisodeTrackingTarget) {
        val shouldPrompt = shouldPromptForRatingInteractor(
            ShouldPromptForRatingInteractor.Param(showId = target.showId, episodeId = target.episodeId),
        )
        if (shouldPrompt) {
            navigator.navigateTo(RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = target.episodeId)))
        }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(uiMessageManager: UiMessageManager): EpisodeTrackingPresenter
    }
}
