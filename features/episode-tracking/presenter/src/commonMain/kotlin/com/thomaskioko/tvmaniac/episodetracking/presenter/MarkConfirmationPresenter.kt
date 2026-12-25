package com.thomaskioko.tvmaniac.episodetracking.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStatus
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.episode.GetMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedParams
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationKind
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationParam
import com.thomaskioko.tvmaniac.episodetracking.nav.MarkConfirmationRoute
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val LOG_TAG = "MarkConfirmation"

@NavDestination(
    route = MarkConfirmationRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class MarkConfirmationPresenter internal constructor(
    @Assisted private val param: MarkConfirmationParam,
    componentContext: ComponentContext,
    private val getMarkCountInteractor: GetMarkCountInteractor,
    private val markWatchedAtInteractor: MarkWatchedAtInteractor,
    private val markEpisodeUnwatchedInteractor: MarkEpisodeUnwatchedInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val dateTimeProvider: DateTimeProvider,
    private val navigator: Navigator,
    private val localizer: Localizer,
    private val logger: Logger,
    private val appScopeLauncher: AppScopeLauncher,
) {

    private val isUnwatch = param.kind == MarkConfirmationKind.UNWATCH
    private val isUpToEpisode = param.kind == MarkConfirmationKind.UP_TO_EPISODE

    private val coroutineScope = componentContext.coroutineScope()
    private val savingState = ObservableLoadingCounter()
    private val markCount = MutableStateFlow<Int?>(null)
    private var isConfirmed = false

    public val state: StateFlow<MarkConfirmationState> = combine(markCount, savingState.observable, ::buildState)
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = buildState(count = null, isSaving = false),
        )

    public val stateValue: Value<MarkConfirmationState> = state.asValue(coroutineScope)

    init {
        if (!isUnwatch) coroutineScope.launch { loadMarkCount() }
    }

    public fun dispatch(action: MarkConfirmationAction) {
        when (action) {
            MarkConfirmationAction.Confirmed -> confirm()
            MarkConfirmationAction.Dismissed -> navigator.dismissOverlay()
        }
    }

    private suspend fun loadMarkCount() {
        markCount.value = getMarkCountInteractor(
            GetMarkCountInteractor.Param(
                target = if (isUpToEpisode) WatchedDateTarget.EPISODE else WatchedDateTarget.SEASON,
                showId = param.showId,
                seasonNumber = param.seasonNumber,
                episodeNumber = if (isUpToEpisode) param.episodeNumber else 0,
                markPrevious = isUpToEpisode,
            ),
        )
    }

    private fun confirm() {
        if (isConfirmed || !canConfirm(markCount.value)) return
        isConfirmed = true
        appScopeLauncher.launch(LOG_TAG) {
            var opensDateSheet = false
            flow {
                opensDateSheet = !isUnwatch && shouldShowDatePickerInteractor()
                if (!opensDateSheet) emitAll(save())
            }
                .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
                .collectStatus(counter = savingState, logger = logger)
            coroutineScope.launch {
                if (opensDateSheet) navigator.navigateTo(dateSheetRoute()) else navigator.dismissOverlay()
            }
        }
    }

    private fun canConfirm(count: Int?): Boolean = isUnwatch || (count != null && count > 0)

    private fun save(): Flow<InvokeStatus> = when (param.kind) {
        MarkConfirmationKind.UNWATCH -> markEpisodeUnwatchedInteractor(
            MarkEpisodeUnwatchedParams(showId = param.showId, episodeId = param.episodeId),
        )
        MarkConfirmationKind.UP_TO_EPISODE -> markWatchedAtInteractor(
            MarkWatchedAtParams(
                target = WatchedDateTarget.EPISODE,
                showId = param.showId,
                episodeId = param.episodeId,
                seasonNumber = param.seasonNumber,
                episodeNumber = param.episodeNumber,
                markPrevious = true,
                watchedAt = dateTimeProvider.nowMillis(),
            ),
        )
        MarkConfirmationKind.SEASON -> markWatchedAtInteractor(
            MarkWatchedAtParams(
                target = WatchedDateTarget.SEASON,
                showId = param.showId,
                seasonNumber = param.seasonNumber,
                watchedAt = dateTimeProvider.nowMillis(),
            ),
        )
    }

    private fun dateSheetRoute(): WatchDateSelectionRoute = WatchDateSelectionRoute(
        WatchDateSelectionParam(
            target = if (isUpToEpisode) WatchDateSelectionTarget.EPISODE else WatchDateSelectionTarget.SEASON,
            showId = param.showId,
            episodeId = if (isUpToEpisode) param.episodeId else 0,
            seasonNumber = param.seasonNumber,
            episodeNumber = if (isUpToEpisode) param.episodeNumber else 0,
            markPrevious = isUpToEpisode,
        ),
    )

    private fun buildState(count: Int?, isSaving: Boolean): MarkConfirmationState {
        val isConfirmEnabled = !isSaving && canConfirm(count)
        if (isUnwatch) {
            return MarkConfirmationState(
                title = localizer.getString(StringResourceKey.DialogTitleEpisodeUnwatched),
                message = localizer.getString(StringResourceKey.DialogMessageEpisodeUnwatched),
                confirmLabel = localizer.getString(StringResourceKey.DialogButtonYes),
                cancelLabel = localizer.getString(StringResourceKey.DialogButtonNo),
                isLoading = isSaving,
                isConfirmEnabled = isConfirmEnabled,
            )
        }
        return MarkConfirmationState(
            title = markTitle(),
            message = when (count) {
                null -> ""
                0 -> localizer.getString(StringResourceKey.DialogMessageNoEpisodesToMark)
                else -> localizer.getPlural(PluralsResourceKey.DialogMessageMarkEpisodeCount, count, count)
            },
            confirmLabel = if (count == null || count == 0) {
                localizer.getString(StringResourceKey.LabelEpisodeActionMarkWatched)
            } else {
                localizer.getString(StringResourceKey.BtnMarkEpisodeCount, count)
            },
            cancelLabel = localizer.getString(StringResourceKey.LabelCancel),
            isLoading = count == null || isSaving,
            isConfirmEnabled = isConfirmEnabled,
        )
    }

    private fun markTitle(): String = if (isUpToEpisode) {
        localizer.getString(
            StringResourceKey.DialogTitleMarkUpToEpisode,
            episodeCode(param.seasonNumber, param.episodeNumber),
        )
    } else {
        localizer.getString(StringResourceKey.DialogTitleMarkSeasonWatched)
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: MarkConfirmationParam): MarkConfirmationPresenter
    }
}
