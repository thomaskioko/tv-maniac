package com.thomaskioko.tvmaniac.episodedetails.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnStop
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.InvokeStatus
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.core.view.onEachStatus
import com.thomaskioko.tvmaniac.data.ratings.api.RatingEntityType
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkEpisodeUnwatchedParams
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtInteractor
import com.thomaskioko.tvmaniac.domain.episode.MarkWatchedAtParams
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeByIdInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeCreditsInteractor
import com.thomaskioko.tvmaniac.domain.episode.ObserveEpisodeHistoryInteractor
import com.thomaskioko.tvmaniac.domain.episode.ShouldShowDatePickerInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveEpisodeRatingsInteractor
import com.thomaskioko.tvmaniac.domain.ratings.ObserveRatingInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.ObservableSeasonDetailsInteractor
import com.thomaskioko.tvmaniac.domain.seasondetails.SeasonDetailsInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeMenuItem
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.personsheet.nav.PersonSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetParam
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetRoute
import com.thomaskioko.tvmaniac.ratingsheet.nav.RatingSheetType
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsRoute
import com.thomaskioko.tvmaniac.seasondetails.nav.SeasonDetailsUiParam
import com.thomaskioko.tvmaniac.seasons.api.SeasonsRepository
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.serializer
import kotlin.coroutines.cancellation.CancellationException

private const val SELECTED_EPISODE_KEY = "SelectedEpisode"
private const val PICKER_STYLE_KEY = "PickerStyle"
private const val LOG_TAG = "EpisodeDetailsPresenter"

@NavDestination(
    route = EpisodeDetailsRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@AssistedInject
public class EpisodeDetailsPresenter internal constructor(
    @Assisted private val param: EpisodeDetailsParam,
    componentContext: ComponentContext,
    private val observeEpisodeByIdInteractor: ObserveEpisodeByIdInteractor,
    private val observeEpisodeHistoryInteractor: ObserveEpisodeHistoryInteractor,
    private val observeEpisodeCreditsInteractor: ObserveEpisodeCreditsInteractor,
    private val observeRatingInteractor: ObserveRatingInteractor,
    private val observeEpisodeRatingsInteractor: ObserveEpisodeRatingsInteractor,
    private val observableSeasonDetailsInteractor: ObservableSeasonDetailsInteractor,
    private val seasonDetailsInteractor: SeasonDetailsInteractor,
    private val observableAdjacentSeasonInteractor: ObservableSeasonDetailsInteractor,
    private val observablePickerSeasonInteractor: ObservableSeasonDetailsInteractor,
    private val seasonsRepository: SeasonsRepository,
    datastoreRepository: DatastoreRepository,
    episodeTrackingFactory: EpisodeTrackingFactory,
    private val markEpisodeUnwatchedInteractor: MarkEpisodeUnwatchedInteractor,
    private val markWatchedAtInteractor: MarkWatchedAtInteractor,
    private val shouldShowDatePickerInteractor: ShouldShowDatePickerInteractor,
    private val dateTimeProvider: DateTimeProvider,
    private val navigator: Navigator,
    mapper: EpisodeDetailsStateMapper,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    private val appScopeLauncher: AppScopeLauncher,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val loadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)
    private val addingPlayIds = MutableStateFlow(emptySet<Long>())
    private val selectedEpisodeId = MutableStateFlow(
        stateKeeper.consume(SELECTED_EPISODE_KEY, Long.serializer()) ?: param.episodeId,
    )
    private val lookups = MutableStateFlow(0)
    private val flags = MutableStateFlow(EpisodeDetailsFlags())
    private val picker = MutableStateFlow(
        PickerSelection(
            style = stateKeeper.consume(PICKER_STYLE_KEY, String.serializer())
                ?.let { saved -> EpisodePickerStyle.entries.firstOrNull { it.name == saved } }
                ?: EpisodePickerStyle.NUMBERS,
        ),
    )
    private val pickerRetries = MutableStateFlow(0)

    private val episodeData: StateFlow<EpisodeData?> = combine(selectedEpisodeId, lookups) { episodeId, _ -> episodeId }
        .flatMapLatest(::observeEpisode)
        .stateIn(scope = coroutineScope, started = SharingStarted.Eagerly, initialValue = null)

    private val adjacentEpisode: Flow<AdjacentEpisode?> = episodeData
        .map { it?.adjacentSeason() }
        .distinctUntilChanged()
        .flatMapLatest { adjacent -> adjacent?.let(::observeAdjacentEpisode) ?: flowOf(null) }

    private val pickerSeason: Flow<PickerSeason?> = combine(picker, episodeData, pickerRetries) { selection, data, retries ->
        selection.season?.takeUnless { data?.season?.hasEpisodesOf(it) == true } to retries
    }
        .distinctUntilChanged()
        .flatMapLatest { (season, _) -> season?.let(::observePickerSeason) ?: flowOf(null) }

    private val status: Flow<EpisodeDetailsStatus> = combine(
        uiMessageManager.message,
        flags,
        loadingState.observable,
        datastoreRepository.observeMultiplePlaysEnabled(),
        episodeTracking.updatingEpisodeIds,
        ::EpisodeDetailsStatus,
    )

    public val state: StateFlow<EpisodeDetailsState> = combine(
        selectedEpisodeId,
        episodeData,
        adjacentEpisode,
        status,
        combine(picker, pickerSeason, ::PickerData),
        ::EpisodeDetailsSnapshot,
    )
        .map(mapper::map)
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EpisodeDetailsState(selectedEpisodeId = selectedEpisodeId.value),
        )

    public val stateValue: Value<EpisodeDetailsState> = state.asValue(coroutineScope)

    init {
        lifecycle.doOnStop { closePicker() }
        stateKeeper.register(SELECTED_EPISODE_KEY, Long.serializer()) { selectedEpisodeId.value }
        stateKeeper.register(PICKER_STYLE_KEY, String.serializer()) { picker.value.style.name }
        coroutineScope.launch {
            episodeData.mapNotNull { it?.season?.param }.distinctUntilChanged().collect { launch { loadSeason(it) } }
        }
    }

    public fun dispatch(action: EpisodeDetailsAction) {
        when (action) {
            is EpisodeDetailsAction.EpisodeSelected -> select(action.id)
            EpisodeDetailsAction.CheckClicked -> onCheckClicked()
            EpisodeDetailsAction.CheckHeld -> currentData()?.let { episodeTracking.onCheckHeld(trackingTarget(it)) }
            EpisodeDetailsAction.RatingClicked -> openRatingSheet()
            EpisodeDetailsAction.ChangeDateClicked -> currentData()?.takeIf { it.history.size == 1 }?.let {
                openDateSheet(it, WatchDateSelectionIntent.EDIT)
            }
            EpisodeDetailsAction.RemoveWatchClicked -> flags.update { it.copy(isRemoveRequested = true) }
            EpisodeDetailsAction.RemoveWatchConfirmed -> removeWatch()
            EpisodeDetailsAction.RemoveWatchDismissed -> flags.update { it.copy(isRemoveRequested = false) }
            EpisodeDetailsAction.WatchAgainClicked -> watchAgain()
            EpisodeDetailsAction.ShowClicked -> currentData()?.let {
                navigator.pushToFront(ShowDetailsRoute(ShowDetailsParam(showId = it.episode.show_id.id)))
            }
            EpisodeDetailsAction.SeasonClicked -> currentData()?.let {
                navigator.navigateTo(
                    SeasonDetailsRoute(
                        SeasonDetailsUiParam(
                            showId = it.episode.show_id.id,
                            seasonId = it.episode.season_id.id,
                            seasonNumber = it.episode.season_number,
                        ),
                    ),
                )
            }
            EpisodeDetailsAction.AdjacentSeasonClicked -> state.value.adjacentSeason?.let { select(it.episodeId) }
            is EpisodeDetailsAction.PersonClicked -> currentData()?.let {
                navigator.navigateTo(PersonSheetRoute(personId = action.id, showId = it.episode.show_id.id))
            }
            EpisodeDetailsAction.BackClicked -> navigator.navigateBack()
            EpisodeDetailsAction.RetryClicked -> retry()
            is EpisodeDetailsAction.MessageShown -> coroutineScope.launch { uiMessageManager.clearMessage(action.id) }
            EpisodeDetailsAction.PickerOpened -> openPicker()
            EpisodeDetailsAction.PickerDismissed -> closePicker()
            is EpisodeDetailsAction.PickerSeasonSelected -> pickSeason(action.number)
            EpisodeDetailsAction.SeasonListOpened -> showSeasonList(true)
            EpisodeDetailsAction.SeasonListClosed -> showSeasonList(false)
            is EpisodeDetailsAction.PickerStyleSelected -> picker.update { it.copy(style = action.style) }
            EpisodeDetailsAction.PickerRetryClicked -> pickerRetries.update { it + 1 }
        }
    }

    private fun select(episodeId: Long) {
        closePicker()
        if (episodeId == selectedEpisodeId.value) return
        flags.update { it.copy(isRemoveRequested = false) }
        selectedEpisodeId.value = episodeId
    }

    private fun openPicker() {
        val season = currentData()?.season?.param ?: return
        picker.update { it.copy(season = season, isChoosingSeason = false) }
    }

    private fun closePicker() {
        picker.update { it.copy(season = null, isChoosingSeason = false) }
    }

    private fun pickSeason(number: Long) {
        val season = currentData()?.season?.seasonParam(number) ?: return
        picker.update { if (it.season == null) it else it.copy(season = season, isChoosingSeason = false) }
    }

    private fun showSeasonList(isChoosingSeason: Boolean) {
        picker.update { if (it.season == null) it else it.copy(isChoosingSeason = isChoosingSeason) }
    }

    private fun currentData(): EpisodeData? = episodeData.value?.takeIf { it.episode.episode_id.id == selectedEpisodeId.value }

    private fun retry() {
        val data = currentData()
        if (data == null || flags.value.failedEpisodeId == selectedEpisodeId.value) {
            lookups.update { it + 1 }
        } else {
            coroutineScope.launch { loadSeason(data.season.param) }
        }
    }

    private fun onCheckClicked() {
        val data = currentData() ?: return
        val target = trackingTarget(data)

        if (data.isWatched) {
            episodeTracking.onMenuItemClicked(target, EpisodeMenuItem.MarkUnwatched)
        } else {
            episodeTracking.onCheckClicked(target)
        }
    }

    private fun trackingTarget(data: EpisodeData) = EpisodeTrackingTarget(
        showId = data.episode.show_id.id,
        seasonId = data.episode.season_id.id,
        episodeId = data.episode.episode_id.id,
        seasonNumber = data.episode.season_number,
        episodeNumber = data.episode.episode_number,
        isWatched = data.isWatched,
        hasAired = data.episode.first_aired?.let { it <= dateTimeProvider.nowMillis() } == true,
        isShowFollowed = false,
        canOpenSeason = true,
        canOpenShow = true,
    )

    private fun openRatingSheet() {
        val data = currentData() ?: return
        navigator.navigateTo(
            RatingSheetRoute(RatingSheetParam(ratingType = RatingSheetType.EPISODE, id = data.episode.episode_id.id)),
        )
    }

    private fun openDateSheet(data: EpisodeData, intent: WatchDateSelectionIntent) {
        navigator.navigateTo(
            WatchDateSelectionRoute(
                WatchDateSelectionParam(
                    target = WatchDateSelectionTarget.EPISODE,
                    showId = data.episode.show_id.id,
                    episodeId = data.episode.episode_id.id,
                    seasonNumber = data.episode.season_number,
                    episodeNumber = data.episode.episode_number,
                    intent = intent,
                ),
            ),
        )
    }

    private fun removeWatch() {
        val data = currentData() ?: return
        if (!flags.value.isRemoveRequested) return
        flags.update { it.copy(isRemoveRequested = false) }

        appScopeLauncher.launch(LOG_TAG) {
            markEpisodeUnwatchedInteractor(
                MarkEpisodeUnwatchedParams(showId = data.episode.show_id.id, episodeId = data.episode.episode_id.id),
            ).collectStatus(
                counter = ObservableLoadingCounter(),
                logger = logger,
                uiMessageManager = uiMessageManager,
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.MarkUnwatched,
            )
        }
    }

    private fun watchAgain() {
        val data = currentData()?.takeIf { state.value.canWatchAgain } ?: return
        val episodeId = data.episode.episode_id.id
        if (episodeId in addingPlayIds.getAndUpdate { it + episodeId }) return

        appScopeLauncher.launch(LOG_TAG) {
            flow {
                if (shouldShowDatePickerInteractor()) {
                    coroutineScope.launch { openDateSheet(data, WatchDateSelectionIntent.WATCH_AGAIN) }
                } else {
                    emitAll(addPlay(data))
                }
            }
                .catch { if (it is CancellationException) throw it else emit(InvokeError(it)) }
                .onCompletion { addingPlayIds.update { ids -> ids - episodeId } }
                .collectStatus(
                    counter = ObservableLoadingCounter(),
                    logger = logger,
                    uiMessageManager = uiMessageManager,
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.MarkWatched,
                )
        }
    }

    private fun addPlay(data: EpisodeData): Flow<InvokeStatus> = markWatchedAtInteractor(
        MarkWatchedAtParams(
            target = WatchedDateTarget.EPISODE,
            showId = data.episode.show_id.id,
            episodeId = data.episode.episode_id.id,
            seasonNumber = data.episode.season_number,
            episodeNumber = data.episode.episode_number,
            watchedAt = dateTimeProvider.nowMillis(),
        ),
    )

    private fun observeEpisode(episodeId: Long): Flow<EpisodeData> {
        observeEpisodeByIdInteractor(episodeId)
        observeEpisodeHistoryInteractor(episodeId)
        observeEpisodeCreditsInteractor(episodeId)
        observeRatingInteractor(ObserveRatingInteractor.Param(type = RatingEntityType.EPISODE, id = episodeId))

        val episode = observeEpisodeByIdInteractor.flow
            .onEach { row -> flags.update { it.copy(failedEpisodeId = episodeId.takeIf { row == null }) } }
            .filterNotNull()
        val season = episode
            .map { SeasonDetailsParam(showId = it.show_id.id, seasonId = it.season_id.id, seasonNumber = it.season_number) }
            .distinctUntilChanged()
            .flatMapLatest(::observeSeason)
            .flatMapLatest { observeRatingsNear(episodeId, it) }

        return combine(
            episode,
            observeEpisodeHistoryInteractor.flow,
            observeEpisodeCreditsInteractor.flow,
            observeRatingInteractor.flow,
            season,
            ::EpisodeData,
        ).catch { error ->
            logger.error(LOG_TAG, "Failed to observe episode $episodeId", error)
            flags.update { it.copy(failedEpisodeId = episodeId) }
        }
    }

    private fun observeRatingsNear(episodeId: Long, season: SeasonData): Flow<SeasonData> {
        observeEpisodeRatingsInteractor(season.episodesNear(episodeId).map { it.id })

        return observeEpisodeRatingsInteractor.flow.map { season.copy(userRatings = it) }
    }

    private fun observeSeason(season: SeasonDetailsParam): Flow<SeasonData> {
        observableSeasonDetailsInteractor(season)

        return combine(
            observableSeasonDetailsInteractor.flow,
            seasonsRepository.observeSeasonsByShowId(season.showId),
        ) { result, showSeasons ->
            SeasonData(
                param = season,
                title = result.seasonDetails.name,
                episodes = result.seasonDetails.episodes,
                cast = result.cast,
                showSeasons = showSeasons,
            )
        }
    }

    private fun observeAdjacentEpisode(adjacent: AdjacentSeason): Flow<AdjacentEpisode?> = flow {
        emit(null)

        observableAdjacentSeasonInteractor(adjacent.param)
        val episodes = observableAdjacentSeasonInteractor.flow.map { it.seasonDetails.episodes }
        if (episodes.first().isEmpty()) coroutineScope.launch { loadAdjacentSeason(adjacent.param) }

        emitAll(
            episodes.map { season ->
                val episode = if (adjacent.isNext) season.firstOrNull() else season.lastOrNull()
                episode?.let { AdjacentEpisode(season = adjacent, episodeId = it.id) }
            },
        )
    }.catch { error ->
        logger.error(LOG_TAG, "Failed to observe season ${adjacent.param.seasonNumber}", error)
        emit(null)
    }

    private fun observePickerSeason(season: SeasonDetailsParam): Flow<PickerSeason> = flow {
        observablePickerSeasonInteractor(season)
        val episodes = observablePickerSeasonInteractor.flow.map { it.seasonDetails.episodes }
        val load = if (episodes.first().isEmpty()) {
            seasonDetailsInteractor(SeasonDetailsInteractor.Param(season)).onEachStatus(ObservableLoadingCounter(), logger)
        } else {
            flowOf(InvokeSuccess)
        }

        emitAll(
            load.flatMapLatest { status ->
                episodes.map { saved ->
                    PickerSeason(
                        param = season,
                        episodes = saved,
                        isLoading = saved.isEmpty() && status == InvokeStarted,
                        error = (status as? InvokeError)?.takeIf { saved.isEmpty() }?.let { loadSeasonMessage(it.throwable) },
                    )
                }
            },
        )
    }.catch { error ->
        logger.error(LOG_TAG, "Failed to observe season ${season.seasonNumber}", error)
        emit(PickerSeason(param = season, episodes = emptyList(), isLoading = false, error = loadSeasonMessage(error)))
    }

    private fun loadSeasonMessage(error: Throwable): String = errorToStringMapper.mapError(error, ErrorAction.LoadSeason)

    private suspend fun loadSeason(season: SeasonDetailsParam) {
        flags.update { it.copy(seasonError = null) }
        seasonDetailsInteractor(SeasonDetailsInteractor.Param(season))
            .onEachStatus(loadingState, logger)
            .filterIsInstance<InvokeError>()
            .collect { error ->
                val data = episodeData.value?.takeIf { it.season.param == season } ?: return@collect
                val selectedId = selectedEpisodeId.value
                if (data.episode.episode_id.id != selectedId && data.season.episodes.none { it.id == selectedId }) return@collect
                val message = errorToStringMapper.mapError(error.throwable, ErrorAction.LoadSeason)
                if (data.season.episodes.isEmpty()) {
                    flags.update { it.copy(seasonError = SeasonError(season = season, message = message)) }
                } else {
                    uiMessageManager.emitMessageIfAbsent(UiMessage(message))
                }
            }
    }

    private suspend fun loadAdjacentSeason(season: SeasonDetailsParam) {
        seasonDetailsInteractor(SeasonDetailsInteractor.Param(season))
            .onEachStatus(loadingState, logger)
            .filterIsInstance<InvokeError>()
            .collect { error ->
                if (currentData()?.adjacentSeason()?.param != season) return@collect
                if (picker.value.let { it.season == season && !it.isChoosingSeason }) return@collect
                uiMessageManager.emitMessageIfAbsent(UiMessage(errorToStringMapper.mapError(error.throwable, ErrorAction.LoadSeason)))
            }
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(param: EpisodeDetailsParam): EpisodeDetailsPresenter
    }
}
