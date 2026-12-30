package com.thomaskioko.tvmaniac.presentation.calendar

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
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.calendar.CalendarWeekCalculator
import com.thomaskioko.tvmaniac.domain.calendar.FetchCalendarInteractor
import com.thomaskioko.tvmaniac.domain.calendar.ObserveCalendarInteractor
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.CdLocked
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarEmpty
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarLockedMessage
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarLockedTitle
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarLoginRequired
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarMoreEpisodes
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelCalendarNoData
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelPremiumBadge
import com.thomaskioko.tvmaniac.i18n.StringResourceKey.LabelUpgradeToPremium
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarDateGroup
import com.thomaskioko.tvmaniac.presentation.calendar.model.CalendarEpisodeItem
import com.thomaskioko.tvmaniac.progress.nav.ProgressPage
import com.thomaskioko.tvmaniac.progress.nav.ProgressRoot
import com.thomaskioko.tvmaniac.progress.nav.scope.ProgressChildScope
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionManager
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine as combineFlows

@ChildPresenter(scope = ProgressChildScope::class, parentScope = ProgressRoot::class)
@Inject
public class CalendarPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val observeCalendarInteractor: ObserveCalendarInteractor,
    private val fetchCalendarInteractor: FetchCalendarInteractor,
    private val accountManager: AccountManager,
    private val subscriptionManager: SubscriptionManager,
    private val calendarWeekCalculator: CalendarWeekCalculator,
    private val calendarStateMapper: CalendarStateMapper,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
    episodeTrackingFactory: EpisodeTrackingFactory,
) : ComponentContext by componentContext, ProgressPage {

    private val coroutineScope = coroutineScope()

    private val loadingState = ObservableLoadingCounter()
    private val uiMessageManager = UiMessageManager()
    private val _state = MutableStateFlow(CalendarState())
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)

    init {
        observeAuthState()
        val _ = observeCalendar()
    }

    public val state: StateFlow<CalendarState> = combine(
        loadingState.observable,
        observeCalendarInteractor.flow,
        accountManager.isConnected,
        subscriptionManager.observeAccess(SubscriptionFeature.Calendar),
        uiMessageManager.message,
        _state,
    ) { isLoading, entries, isLoggedIn, hasCalendarAccess, message, currentState ->
        currentState.copy(
            isLoading = isLoading && entries.isEmpty(),
            isRefreshing = isLoading,
            isLoggedIn = isLoggedIn,
            isLocked = !hasCalendarAccess,
            lockedTitle = calendarStateMapper.getString(LabelCalendarLockedTitle),
            lockedMessage = calendarStateMapper.getString(LabelCalendarLockedMessage),
            lockedBadgeText = calendarStateMapper.getString(LabelPremiumBadge),
            lockedActionText = calendarStateMapper.getString(LabelUpgradeToPremium),
            lockedContentDescription = calendarStateMapper.getString(CdLocked),
            weekLabel = calendarWeekCalculator.formatWeekLabel(currentState.weekOffset),
            canNavigatePrevious = currentState.weekOffset > 0,
            canNavigateNext = isLoggedIn,
            dateGroups = calendarStateMapper.toCalendarDateGroups(entries).withMenuItems(),
            emptyTitle = calendarStateMapper.getString(LabelCalendarNoData),
            emptyMessage = calendarStateMapper.getString(LabelCalendarEmpty),
            loginTitle = calendarStateMapper.getString(LabelCalendarNoData),
            loginMessage = calendarStateMapper.getString(LabelCalendarLoginRequired),
            moreEpisodesFormat = calendarStateMapper.getString(LabelCalendarMoreEpisodes),
            message = message,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = CalendarState(),
    )

    override val showLoadingIndicator: Flow<Boolean> = state.map { it.isLoading }

    public val stateValue: Value<CalendarState> = state.asValue(coroutineScope)

    public fun dispatch(action: CalendarAction) {
        if (state.value.isLocked && action !is MessageShown && action !is CalendarUpgradeClicked) return
        when (action) {
            is CalendarUpgradeClicked -> Unit
            is RefreshCalendar -> fetchCalendar(forceRefresh = true)

            is NavigateToPreviousWeek -> navigateToPreviousWeek()
            is NavigateToNextWeek -> navigateToNextWeek()
            is EpisodeCardClicked -> navigator.navigateTo(
                action.episodeId?.let { EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = it)) }
                    ?: ShowDetailsRoute(ShowDetailsParam(showId = action.showId)),
            )
            is MessageShown -> clearMessage(action.id)
            is CalendarAction.EpisodeMenuItemClicked ->
                state.value.dateGroups.flatMap { it.episodes }
                    .firstOrNull { it.episodeId == action.episodeId }
                    ?.trackingTarget()
                    ?.let { episodeTracking.onMenuItemClicked(it, action.item) }
        }
    }

    private fun ImmutableList<CalendarDateGroup>.withMenuItems(): ImmutableList<CalendarDateGroup> = map { group ->
        group.copy(
            episodes = group.episodes
                .map { it.copy(menuItems = it.trackingTarget()?.let(episodeTracking::menuItems) ?: persistentListOf()) }
                .toImmutableList(),
        )
    }.toImmutableList()

    private fun CalendarEpisodeItem.trackingTarget(): EpisodeTrackingTarget? {
        return EpisodeTrackingTarget(
            showId = showId,
            seasonId = seasonId ?: return null,
            episodeId = episodeId ?: return null,
            seasonNumber = seasonNumber.toLong(),
            episodeNumber = episodeNumber.toLong(),
            isWatched = isWatched,
            hasAired = hasAired,
            isShowFollowed = isShowFollowed,
            canOpenSeason = true,
            canOpenShow = true,
        )
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            combineFlows(
                accountManager.isConnected,
                subscriptionManager.observeAccess(SubscriptionFeature.Calendar),
            ) { isLoggedIn, hasCalendarAccess -> isLoggedIn && hasCalendarAccess }
                .distinctUntilChanged()
                .collect { canLoad ->
                    if (canLoad) {
                        fetchCalendar()
                    }
                }
        }
    }

    private fun observeCalendar(): Pair<Long, Long> {
        val week = calendarWeekCalculator.getWeekEpochRange(_state.value.weekOffset)
        val (startEpoch, endEpoch) = week
        observeCalendarInteractor(
            ObserveCalendarInteractor.Params(
                startDate = startEpoch,
                endDate = endEpoch,
            ),
        )
        return week
    }

    private fun fetchCalendar(forceRefresh: Boolean = false) {
        val (startEpoch, endEpoch) = observeCalendar()
        coroutineScope.launch {
            fetchCalendarInteractor(
                FetchCalendarInteractor.Params(
                    startDate = startEpoch,
                    endDate = endEpoch,
                    forceRefresh = forceRefresh,
                ),
            ).collectStatus(
                counter = loadingState,
                logger = logger,
                uiMessageManager = uiMessageManager,
                sourceId = "Calendar",
                errorToStringMapper = errorToStringMapper,
                errorAction = ErrorAction.LoadCalendar,
            )
        }
    }

    private fun navigateToPreviousWeek() {
        if (_state.value.weekOffset > 0) {
            _state.update { it.copy(weekOffset = it.weekOffset - 1) }
            fetchCalendar()
        }
    }

    private fun navigateToNextWeek() {
        _state.update { it.copy(weekOffset = it.weekOffset + 1) }
        fetchCalendar()
    }

    private fun clearMessage(id: Long) {
        coroutineScope.launch {
            uiMessageManager.clearMessage(id)
        }
    }
}
