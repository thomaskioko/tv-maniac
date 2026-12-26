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
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.core.view.launchUpdating
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeWatchedParams
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.followedshows.UnfollowShowInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItemModel
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTracking
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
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
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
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
    private val unfollowShowInteractor: UnfollowShowInteractor,
    private val localizer: Localizer,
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
                    openDateSheet(target, watchedIntent = WatchDateSelectionIntent.WATCH_AGAIN)
                } else {
                    emitAll(markWatched(target))
                }
            }
                .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
                .onEach { status -> if (status == InvokeSuccess) promptForRating(target) }
        }
    }

    override fun onCheckHeld(target: EpisodeTrackingTarget) {
        openDateSheet(target, watchedIntent = WatchDateSelectionIntent.EDIT)
    }

    override fun menuItems(target: EpisodeTrackingTarget): ImmutableList<EpisodeMenuItemModel> {
        val marks = when {
            !target.hasAired -> emptyList()
            target.isWatched -> listOf(EpisodeMenuItem.MarkUnwatched, EpisodeMenuItem.MarkSeason)
            else -> listOf(EpisodeMenuItem.MarkWatched, EpisodeMenuItem.MarkUpToHere, EpisodeMenuItem.MarkSeason)
        }
        val links = listOfNotNull(
            EpisodeMenuItem.OpenShow.takeIf { target.canOpenShow },
            EpisodeMenuItem.OpenSeason.takeIf { target.canOpenSeason },
        )
        val rating = listOfNotNull(EpisodeMenuItem.Rate.takeIf { target.hasAired })
        val tracking = listOfNotNull(EpisodeMenuItem.StopTracking.takeIf { target.isShowFollowed })

        return listOf(marks, links, rating, tracking)
            .filter { it.isNotEmpty() }
            .flatMapIndexed { group, items ->
                items.mapIndexed { index, item ->
                    EpisodeMenuItemModel(
                        item = item,
                        label = label(item, target),
                        isDestructive = item == EpisodeMenuItem.StopTracking,
                        startsGroup = group > 0 && index == 0,
                    )
                }
            }
            .toImmutableList()
    }

    override fun onMenuItemClicked(target: EpisodeTrackingTarget, item: EpisodeMenuItem) {
        when (item) {
            EpisodeMenuItem.MarkWatched -> onCheckClicked(target)
            EpisodeMenuItem.MarkUnwatched -> openConfirmation(MarkConfirmationKind.UNWATCH, target)
            EpisodeMenuItem.MarkUpToHere -> openConfirmation(MarkConfirmationKind.UP_TO_EPISODE, target)
            EpisodeMenuItem.MarkSeason -> openConfirmation(MarkConfirmationKind.SEASON, target)
            EpisodeMenuItem.OpenShow -> navigator.pushToFront(ShowDetailsRoute(ShowDetailsParam(showId = target.showId)))
            EpisodeMenuItem.OpenSeason -> navigator.pushToFront(
                SeasonDetailsRoute(
                    SeasonDetailsUiParam(showId = target.showId, seasonId = target.seasonId, seasonNumber = target.seasonNumber),
                ),
            )
            EpisodeMenuItem.Rate -> openRatingSheet(target)
            EpisodeMenuItem.StopTracking -> stopTracking(target)
        }
    }

    private fun label(item: EpisodeMenuItem, target: EpisodeTrackingTarget): String = when (item) {
        EpisodeMenuItem.MarkWatched -> localizer.getString(
            StringResourceKey.LabelEpisodeMenuMarkWatched,
            episodeCode(target.seasonNumber, target.episodeNumber),
        )
        EpisodeMenuItem.MarkUnwatched -> localizer.getString(
            StringResourceKey.LabelEpisodeMenuMarkUnwatched,
            episodeCode(target.seasonNumber, target.episodeNumber),
        )
        EpisodeMenuItem.MarkUpToHere -> localizer.getString(StringResourceKey.LabelEpisodeMenuMarkUpToHere)
        EpisodeMenuItem.MarkSeason -> localizer.getString(StringResourceKey.LabelEpisodeMenuMarkSeason)
        EpisodeMenuItem.OpenShow -> localizer.getString(StringResourceKey.LabelEpisodeActionOpenShow)
        EpisodeMenuItem.OpenSeason -> localizer.getString(StringResourceKey.LabelEpisodeActionOpenSeason)
        EpisodeMenuItem.Rate -> localizer.getString(StringResourceKey.LabelActionRateEpisode)
        EpisodeMenuItem.StopTracking -> localizer.getString(StringResourceKey.Unfollow)
    }

    private fun openConfirmation(kind: MarkConfirmationKind, target: EpisodeTrackingTarget) {
        navigator.navigateTo(
            MarkConfirmationRoute(
                MarkConfirmationParam(
                    kind = kind,
                    showId = target.showId,
                    episodeId = target.episodeId,
                    seasonNumber = target.seasonNumber,
                    episodeNumber = target.episodeNumber,
                ),
            ),
        )
    }

    private fun stopTracking(target: EpisodeTrackingTarget) {
        coroutineScope.launch {
            unfollowShowInteractor(target.showId).collectStatus(
                counter = loadingState,
                logger = logger,
                uiMessageManager = uiMessageManager,
                sourceId = LOG_TAG,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.UpdateLibrary,
            )
        }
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

    private fun openDateSheet(target: EpisodeTrackingTarget, watchedIntent: WatchDateSelectionIntent) {
        navigator.navigateTo(
            WatchDateSelectionRoute(
                WatchDateSelectionParam(
                    target = WatchDateSelectionTarget.EPISODE,
                    showId = target.showId,
                    episodeId = target.episodeId,
                    seasonNumber = target.seasonNumber,
                    episodeNumber = target.episodeNumber,
                    intent = if (target.isWatched) watchedIntent else WatchDateSelectionIntent.MARK,
                ),
            ),
        )
    }

    private suspend fun promptForRating(target: EpisodeTrackingTarget) {
        val shouldPrompt = shouldPromptForRatingInteractor(
            ShouldPromptForRatingInteractor.Param(showId = target.showId, episodeId = target.episodeId),
        )
        if (shouldPrompt) {
            openRatingSheet(target)
        }
    }

    private fun openRatingSheet(target: EpisodeTrackingTarget) {
        navigator.navigateTo(RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = target.episodeId)))
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(uiMessageManager: UiMessageManager): EpisodeTrackingPresenter
    }
}
