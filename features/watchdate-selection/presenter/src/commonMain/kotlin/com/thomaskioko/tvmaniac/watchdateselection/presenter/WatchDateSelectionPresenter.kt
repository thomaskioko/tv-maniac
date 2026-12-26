package com.thomaskioko.tvmaniac.watchdateselection.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreateSimple
import com.arkivanov.essenty.lifecycle.doOnStart
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.db.EpisodeById
import com.thomaskioko.tvmaniac.domain.episode.GetMarkCountInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ShouldPromptForRatingInteractor
import com.thomaskioko.tvmaniac.domain.rewatch.ObserveEpisodeRewatchesInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObservableShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.model.ShowDetails
import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.api.WatchedDate
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.api.model.PreviousEpisodeWatch
import com.thomaskioko.tvmaniac.i18n.PluralsResourceKey
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionIntent
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionParam
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionRoute
import com.thomaskioko.tvmaniac.watchdateselection.nav.WatchDateSelectionTarget
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable

@NavDestination(
    route = WatchDateSelectionRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.OVERLAY,
)
@AssistedInject
public class WatchDateSelectionPresenter internal constructor(
    @Assisted private val param: WatchDateSelectionParam,
    private val componentContext: ComponentContext,
    observeEpisodeByIdInteractor: ObserveEpisodeByIdInteractor,
    observeEpisodeRewatchesInteractor: ObserveEpisodeRewatchesInteractor,
    observableShowDetailsInteractor: ObservableShowDetailsInteractor,
    private val getMarkCountInteractor: GetMarkCountInteractor,
    private val episodeRepository: EpisodeRepository,
    private val markWatchedAtInteractor: MarkWatchedAtInteractor,
    private val shouldPromptForRatingInteractor: ShouldPromptForRatingInteractor,
    private val dateTimeProvider: DateTimeProvider,
    private val navigator: Navigator,
    private val localizer: Localizer,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    private val appScopeLauncher: AppScopeLauncher,
) {

    private val target = when (param.target) {
        WatchDateSelectionTarget.EPISODE -> WatchedDateTarget.EPISODE
        WatchDateSelectionTarget.SEASON -> WatchedDateTarget.SEASON
        WatchDateSelectionTarget.SHOW -> WatchedDateTarget.SHOW
    }

    private val isSingleEpisode = target == WatchedDateTarget.EPISODE && !param.markPrevious

    private val isEdit = param.intent == WatchDateSelectionIntent.EDIT

    private val coroutineScope = componentContext.coroutineScope()
    private val markLoadingState = ObservableLoadingCounter()
    private val uiMessageManager = componentContext.instanceKeeper.getOrCreateSimple(key = "uiMessageManager") { UiMessageManager() }
    private val savedSelection = componentContext.stateKeeper.consume(SELECTION_KEY, SavedSelection.serializer())
    private val sheetData = componentContext.instanceKeeper.getOrCreateSimple(key = "sheetData") {
        MutableStateFlow(
            savedSelection?.let {
                SheetData(selected = it.selected, pickedAt = it.pickedAt, attemptedDates = it.attemptedDates)
            } ?: SheetData(),
        )
    }
    private val finishedSave = componentContext.instanceKeeper.getOrCreateSimple(key = "finishedSave") {
        MutableStateFlow<FinishedSave?>(null)
    }

    private val episode: StateFlow<EpisodeById?> = observeEpisodeByIdInteractor.flow
        .stateIn(scope = coroutineScope, started = SharingStarted.Eagerly, initialValue = null)

    private val rewatchCount: StateFlow<Long> = observeEpisodeRewatchesInteractor.flow
        .stateIn(scope = coroutineScope, started = SharingStarted.Eagerly, initialValue = 0L)

    private val show: StateFlow<ShowDetails?> = observableShowDetailsInteractor.flow
        .stateIn(scope = coroutineScope, started = SharingStarted.Eagerly, initialValue = null)

    private val sheetTitle = localizer.getString(StringResourceKey.LabelWatchedDateTitle)
    private val editTitle = localizer.getString(StringResourceKey.LabelWatchedDateEditTitle)
    private val justNowLabel = localizer.getString(StringResourceKey.LabelWatchedDateJustNow)
    private val releaseDateLabel = localizer.getString(StringResourceKey.LabelWatchedDateReleaseDate)
    private val otherDateLabel = localizer.getString(StringResourceKey.LabelWatchedDateOther)
    private val unknownDateLabel = localizer.getString(StringResourceKey.LabelWatchedDateUnknown)
    private val unknownDateDisplayLabel = localizer.getString(StringResourceKey.LabelWatchedDateUnknownDisplay)
    private val unknownDateDetail = localizer.getString(StringResourceKey.LabelWatchedDateUnknownDetail)
    private val markWatchedLabel = localizer.getString(StringResourceKey.LabelEpisodeActionMarkWatched)

    public val state: StateFlow<WatchDateSelectionState> =
        combine(episode, rewatchCount, show, sheetData, uiMessageManager.message, ::buildState)
            .stateIn(
                scope = coroutineScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = buildState(episode = null, rewatchCount = 0L, show = null, data = sheetData.value, error = null),
            )

    public val stateValue: Value<WatchDateSelectionState> = state.asValue(coroutineScope)

    init {
        componentContext.stateKeeper.register(SELECTION_KEY, SavedSelection.serializer()) {
            SavedSelection(
                selected = sheetData.value.selected,
                pickedAt = sheetData.value.pickedAt,
                attemptedDates = sheetData.value.attemptedDates,
            )
        }
        observeEpisodeByIdInteractor(param.episodeId)
        observeEpisodeRewatchesInteractor(param.episodeId)
        observableShowDetailsInteractor(param.showId)
        coroutineScope.launch { if (isSingleEpisode) loadPreviousWatch() else loadMarkCount() }
        coroutineScope.launch {
            val save = finishedSave.filterNotNull().first()
            onceStarted { coroutineScope.launch { close(save) } }
        }
    }

    public fun dispatch(action: WatchDateSelectionAction) {
        when (action) {
            is WatchDateSelectionAction.OptionSelected -> select(action.option)
            is WatchDateSelectionAction.DatePicked -> pick(action.date, action.time)
            WatchDateSelectionAction.Confirmed -> confirm()
            WatchDateSelectionAction.Dismissed -> navigator.dismissOverlay()
            is WatchDateSelectionAction.MessageShown -> coroutineScope.launch { uiMessageManager.clearMessage(action.id) }
        }
    }

    private suspend fun loadPreviousWatch() {
        val previousWatch = episodeRepository.getPreviousEpisodeWatch(param.showId, param.seasonNumber, param.episodeNumber)
            ?.takeUnless { WatchedDate.isUnknown(it.watchedAt) }
        sheetData.update { it.copy(previousWatch = previousWatch) }
    }

    private suspend fun loadMarkCount() {
        flow {
            emit(InvokeStarted)
            val markCount = getMarkCountInteractor(
                GetMarkCountInteractor.Param(
                    target = target,
                    showId = param.showId,
                    seasonNumber = param.seasonNumber,
                    episodeNumber = param.episodeNumber,
                    markPrevious = param.markPrevious,
                ),
            )
            sheetData.update { it.copy(markCount = markCount) }
            emit(InvokeSuccess)
        }
            .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
            .collectStatus(
                counter = markLoadingState,
                logger = logger,
                uiMessageManager = uiMessageManager,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.MarkWatched,
            )
    }

    private fun select(option: WatchDateOption) {
        if (!isSelectable(option)) return
        sheetData.update { it.copy(selected = option) }
    }

    private fun pick(date: LocalDate, time: LocalTime) {
        sheetData.update { it.copy(selected = WatchDateOption.Picked, pickedAt = pickedDateTime(date, time)) }
    }

    private fun isSelectable(option: WatchDateOption): Boolean = when (option) {
        WatchDateOption.JustNow, WatchDateOption.Unknown -> true
        WatchDateOption.ReleaseDate -> isReleaseDateEnabled(episode.value)
        WatchDateOption.SameAsPrevious -> sheetData.value.previousWatch != null
        WatchDateOption.Picked -> sheetData.value.pickedAt != null
    }

    private fun confirm() {
        val data = sheetData.value
        if (data.stateAtConfirm != null || !isSelectable(data.selected)) return
        val stateAtConfirm = buildState(episode.value, rewatchCount.value, show.value, data, error = null)
        sheetData.update { it.copy(stateAtConfirm = stateAtConfirm) }
        when (data.selected) {
            WatchDateOption.JustNow -> markWatched(watchedAt = dateTimeProvider.nowMillis())
            WatchDateOption.ReleaseDate -> markWatched(useReleaseDate = true)
            WatchDateOption.SameAsPrevious -> markWatched(watchedAt = data.previousWatch?.watchedAt)
            WatchDateOption.Unknown -> markWatched(watchedAt = WatchedDate.UNKNOWN_MILLIS)
            WatchDateOption.Picked -> markWatched(watchedAt = data.pickedAt)
        }
    }

    private fun buildState(
        episode: EpisodeById?,
        rewatchCount: Long,
        show: ShowDetails?,
        data: SheetData,
        error: UiMessage?,
    ): WatchDateSelectionState = data.stateAtConfirm?.copy(error = error) ?: WatchDateSelectionState(
        title = if (isEditing(episode = episode, rewatchCount = rewatchCount, data = data)) editTitle else sheetTitle,
        subtitle = subtitle(episode, show, data.markCount),
        posterUrl = show?.posterImageUrl,
        confirmLabel = confirmLabel(data.markCount),
        options = options(episode, data),
        selected = data.selected,
        currentWatchedAtLabel = currentWatchedAtLabel(episode = episode, rewatchCount = rewatchCount, data = data),
        maxSelectableDate = today(),
        error = error,
    )

    private fun subtitle(episode: EpisodeById?, show: ShowDetails?, markCount: Int?): String {
        val markedEpisodes = if (isSingleEpisode) {
            episodeCode(param.seasonNumber, param.episodeNumber)
        } else {
            markCount?.let { localizer.getPlural(PluralsResourceKey.EpisodeCount, it, it) }
        }
        return listOfNotNull(show?.title ?: episode?.show_name, markedEpisodes).joinToString(" · ")
    }

    private fun confirmLabel(markCount: Int?): String = if (markCount == null || markCount == 0) {
        markWatchedLabel
    } else {
        localizer.getPlural(PluralsResourceKey.BtnMarkEpisodesWatched, markCount, markCount)
    }

    private fun options(episode: EpisodeById?, data: SheetData): ImmutableList<WatchDateOptionModel> = listOfNotNull(
        WatchDateOptionModel(
            option = WatchDateOption.JustNow,
            label = justNowLabel,
            detail = displayDateTime(dateTimeProvider.nowMillis()),
            isEnabled = true,
        ),
        WatchDateOptionModel(
            option = WatchDateOption.ReleaseDate,
            label = releaseDateLabel,
            detail = releaseDateDetail(episode),
            isEnabled = isReleaseDateEnabled(episode),
        ),
        data.previousWatch?.let(::sameAsPreviousOption),
        WatchDateOptionModel(
            option = WatchDateOption.Unknown,
            label = unknownDateLabel,
            detail = unknownDateDetail,
            isEnabled = true,
        ),
        WatchDateOptionModel(
            option = WatchDateOption.Picked,
            label = otherDateLabel,
            detail = data.pickedAt?.let(::displayDateTime),
            isEnabled = true,
        ),
    ).toImmutableList()

    private fun sameAsPreviousOption(previousWatch: PreviousEpisodeWatch) = WatchDateOptionModel(
        option = WatchDateOption.SameAsPrevious,
        label = localizer.getString(
            StringResourceKey.LabelWatchedDateSameAsPrevious,
            episodeCode(previousWatch.seasonNumber, previousWatch.episodeNumber),
        ),
        detail = displayDateTime(previousWatch.watchedAt),
        isEnabled = true,
    )

    private fun episodeCode(seasonNumber: Long, episodeNumber: Long): String =
        "S${seasonNumber.toString().padStart(2, '0')}E${episodeNumber.toString().padStart(2, '0')}"

    private fun releaseDateDetail(episode: EpisodeById?): String? {
        if (!isSingleEpisode) return null
        return WatchedDate.releaseDateMillis(episode?.first_aired, episode?.runtime)?.let(::displayDateTime)
    }

    private fun displayDateTime(epochMillis: Long): String =
        dateTimeProvider.epochToDisplayDateTime(epochMillis, dateTimeProvider.getTimeZone())

    private fun isReleaseDateEnabled(episode: EpisodeById?): Boolean = when (target) {
        WatchedDateTarget.EPISODE -> episode?.first_aired != null
        WatchedDateTarget.SEASON, WatchedDateTarget.SHOW -> true
    }

    private fun isEditing(episode: EpisodeById?, rewatchCount: Long, data: SheetData): Boolean = when (target) {
        WatchedDateTarget.EPISODE ->
            episode != null && episode.is_watched != 0L && rewatchCount == 0L &&
                (if (data.attemptedDates.isEmpty()) isEdit else episode.watched_at in data.attemptedDates)
        WatchedDateTarget.SEASON, WatchedDateTarget.SHOW -> isEdit
    }

    private fun currentWatchedAtLabel(episode: EpisodeById?, rewatchCount: Long, data: SheetData): String? {
        if (!isEditing(episode = episode, rewatchCount = rewatchCount, data = data)) return null
        val watchedAt = episode?.watched_at ?: return null
        return if (WatchedDate.isUnknown(watchedAt)) {
            unknownDateDisplayLabel
        } else {
            displayDateTime(watchedAt)
        }
    }

    private fun today(): LocalDate =
        dateTimeProvider.now().toLocalDateTime(dateTimeProvider.getTimeZone()).date

    private fun pickedDateTime(date: LocalDate, time: LocalTime): Long {
        val picked = LocalDateTime(date, time)
            .toInstant(dateTimeProvider.getTimeZone())
            .toEpochMilliseconds()
        return minOf(picked, dateTimeProvider.nowMillis())
    }

    private fun markWatched(watchedAt: Long? = null, useReleaseDate: Boolean = false) {
        var isStored = false
        val earlierDates = sheetData.value.attemptedDates
        rememberAttempt(episode = episode.value, watchedAt = watchedAt, useReleaseDate = useReleaseDate)
        appScopeLauncher.launch(TAG) {
            var wasWatched = false
            var isFailed = false
            val closeOnStored = {
                isStored = true
                finishedSave.value = FinishedSave(asksForRating = false)
            }
            flow {
                emit(InvokeStarted)
                val storedEpisode = episodeRepository.observeEpisodeById(param.episodeId).first()
                wasWatched = storedEpisode != null && storedEpisode.is_watched != 0L
                rememberAttempt(episode = storedEpisode, watchedAt = watchedAt, useReleaseDate = useReleaseDate)
                emitAll(
                    markWatchedAtInteractor(
                        markParams(
                            watchedAt = watchedAt,
                            useReleaseDate = useReleaseDate,
                            earlierDates = earlierDates,
                            onStored = closeOnStored,
                        ),
                    )
                        .filter { it != InvokeStarted },
                )
            }
                .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
                .map { status ->
                    if (status !is InvokeError || !isStored) return@map status
                    logger.error(TAG, "Failed after the viewing was stored", status.throwable)
                    InvokeSuccess
                }
                .onEach { if (it is InvokeError) isFailed = true }
                .collectStatus(
                    counter = ObservableLoadingCounter(),
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.MarkWatched,
                )
            if (isStored) return@launch
            if (isFailed) {
                allowConfirm()
                return@launch
            }
            finishedSave.value = FinishedSave(asksForRating = !wasWatched)
        }.invokeOnCompletion { cause ->
            if (cause is CancellationException && !isStored) allowConfirm()
        }
    }

    private suspend fun close(save: FinishedSave) {
        val ratingRoute = if (save.asksForRating) ratingRouteOrNull() else save.ratingRoute
        finishedSave.value = FinishedSave(asksForRating = false, ratingRoute = ratingRoute)
        onceStarted {
            navigator.dismissOverlay()
            if (ratingRoute != null) navigator.navigateTo(ratingRoute)
        }
    }

    private fun onceStarted(block: () -> Unit) {
        componentContext.lifecycle.doOnStart(isOneTime = true, block = block)
    }

    private fun allowConfirm() {
        sheetData.update { it.copy(stateAtConfirm = null) }
    }

    private fun rememberAttempt(episode: EpisodeById?, watchedAt: Long?, useReleaseDate: Boolean) {
        val isSheetViewing = when {
            episode == null -> param.intent == WatchDateSelectionIntent.MARK || sheetData.value.attemptedDates.isNotEmpty()
            episode.is_watched == 0L -> true
            else -> episode.watched_at in sheetData.value.attemptedDates
        }
        if (!isSingleEpisode || !isSheetViewing) return
        val date = if (useReleaseDate) WatchedDate.releaseDateMillis(episode?.first_aired, episode?.runtime) else watchedAt
        if (date != null) sheetData.update { it.copy(attemptedDates = it.attemptedDates + date) }
    }

    private fun markParams(
        watchedAt: Long?,
        useReleaseDate: Boolean,
        earlierDates: Set<Long>,
        onStored: () -> Unit,
    ) = MarkWatchedAtParams(
        target = target,
        showId = param.showId,
        episodeId = param.episodeId,
        seasonNumber = param.seasonNumber,
        episodeNumber = param.episodeNumber,
        markPrevious = param.markPrevious,
        isEdit = isEdit && sheetData.value.attemptedDates.isEmpty(),
        attemptedDates = earlierDates,
        watchedAt = watchedAt,
        useReleaseDate = useReleaseDate,
        onStored = onStored,
    )

    private suspend fun ratingRouteOrNull(): RatingSheetRoute? {
        if (!isSingleEpisode) return null
        val shouldRate = try {
            shouldPromptForRatingInteractor(
                ShouldPromptForRatingInteractor.Param(
                    showId = param.showId,
                    episodeId = param.episodeId,
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            logger.error(TAG, "Failed to check the rating prompt", failure)
            false
        }
        if (!shouldRate) return null
        return RatingSheetRoute(
            RatingSheetParam(
                ratingType = RatingSheetType.EPISODE,
                id = param.episodeId,
            ),
        )
    }

    private data class SheetData(
        val selected: WatchDateOption = WatchDateOption.JustNow,
        val pickedAt: Long? = null,
        val previousWatch: PreviousEpisodeWatch? = null,
        val markCount: Int? = null,
        val attemptedDates: Set<Long> = emptySet(),
        val stateAtConfirm: WatchDateSelectionState? = null,
    )

    private data class FinishedSave(val asksForRating: Boolean, val ratingRoute: RatingSheetRoute? = null)

    @Serializable
    private data class SavedSelection(
        val selected: WatchDateOption,
        val pickedAt: Long?,
        val attemptedDates: Set<Long> = emptySet(),
    )

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: WatchDateSelectionParam): WatchDateSelectionPresenter
    }

    private companion object {
        private const val SELECTION_KEY = "WatchDateSelection"
        private const val TAG = "WatchDateSelectionPresenter"
    }
}
