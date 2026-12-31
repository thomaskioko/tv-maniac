package com.thomaskioko.tvmaniac.discover.presenter.upnext

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.discover.nav.DiscoverRoot
import com.thomaskioko.tvmaniac.discover.nav.scope.DiscoverChildScope
import com.thomaskioko.tvmaniac.discover.presenter.model.DiscoverCardStyle
import com.thomaskioko.tvmaniac.discover.presenter.model.NextEpisodeUiModel
import com.thomaskioko.tvmaniac.domain.continuewatching.ObserveUpNextInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextResult
import com.thomaskioko.tvmaniac.domain.episode.EpisodeMarkEvents
import com.thomaskioko.tvmaniac.domain.episode.episodeCode
import com.thomaskioko.tvmaniac.domain.episode.episodeScore
import com.thomaskioko.tvmaniac.domain.episode.formatAirDate
import com.thomaskioko.tvmaniac.domain.episode.holdWhileMarked
import com.thomaskioko.tvmaniac.domain.episode.runtimeLabel
import com.thomaskioko.tvmaniac.domain.episode.watchedLabel
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsParam
import com.thomaskioko.tvmaniac.episodedetails.nav.EpisodeDetailsRoute
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingFactory
import com.thomaskioko.tvmaniac.episodetracking.nav.EpisodeTrackingTarget
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetParam
import com.thomaskioko.tvmaniac.espisodedetails.nav.model.EpisodeSheetRoute
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.progress.nav.UpNextRoute
import com.thomaskioko.tvmaniac.upnext.api.model.UpNextEpisode
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@ChildPresenter(scope = DiscoverChildScope::class, parentScope = DiscoverRoot::class)
@Inject
public class DiscoverUpNextPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val datastoreRepository: DatastoreRepository,
    private val localizer: Localizer,
    private val dateTimeProvider: DateTimeProvider,
    episodeMarkEvents: EpisodeMarkEvents,
    observeUpNextInteractor: ObserveUpNextInteractor,
    episodeTrackingFactory: EpisodeTrackingFactory,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val uiMessageManager = UiMessageManager()
    private val episodeTracking = episodeTrackingFactory.create(childContext(key = "EpisodeTracking"), uiMessageManager)

    private val cardStyleLock = Mutex()
    private val initialState = DiscoverUpNextState(cardStyleLabel = localizer.getString(StringResourceKey.CdToggleListStyle))

    public val state: StateFlow<DiscoverUpNextState> = combine(
        observeUpNextInteractor.flow.holdWhileMarked(
            episodeMarkEvents = episodeMarkEvents,
            episodeIds = { result -> result.episodes.map { it.episodeId } },
            viewKey = { it.sortOption },
        ).runningReduce { previous, current ->
            current.copy(list = current.list.keepOrderOf(previous.list))
        }.map { (result, markedEpisodeIds) ->
            result.episodes
                .map { it.toUiModel(dateTimeProvider).withWatchedLabel(markedEpisodeIds) }
                .toImmutableList()
        },
        datastoreRepository.observeEpisodeCardStyle(),
        episodeTracking.updatingEpisodeIds,
    ) { nextEpisodes, cardStyle, updatingEpisodeIds ->
        initialState.copy(
            nextEpisodes = nextEpisodes,
            cardStyle = cardStyle.toDiscoverCardStyle(),
            updatingEpisodeIds = updatingEpisodeIds,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = initialState,
    )

    internal val message: StateFlow<UiMessage?> = uiMessageManager.message.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = null,
    )

    public val stateValue: Value<DiscoverUpNextState> = state.asValue(coroutineScope)

    public fun dispatch(action: DiscoverUpNextAction) {
        when (action) {
            is DiscoverEpisodeClicked -> navigator.navigateTo(EpisodeDetailsRoute(EpisodeDetailsParam(episodeId = action.episodeId)))
            is DiscoverEpisodeLongPressed -> navigator.navigateTo(EpisodeSheetRoute(EpisodeSheetParam(episodeId = action.episodeId)))
            UpNextMoreClicked -> navigator.navigateTo(UpNextRoute)
            DiscoverCardStyleToggled -> coroutineScope.launch {
                cardStyleLock.withLock {
                    datastoreRepository.saveEpisodeCardStyle(datastoreRepository.observeEpisodeCardStyle().first().next)
                }
            }
            is DiscoverEpisodeCheckClicked -> rowTarget(action.episodeId)?.let(episodeTracking::onCheckClicked)
            is DiscoverEpisodeCheckLongPressed -> rowTarget(action.episodeId)?.let(episodeTracking::onCheckHeld)
        }
    }

    internal fun clearMessage(id: Long, shown: UiMessage?) {
        uiMessageManager.clearMessagesLike(id, shown)
    }

    private fun rowTarget(episodeId: Long): EpisodeTrackingTarget? =
        state.value.nextEpisodes.firstOrNull { it.episodeId == episodeId && it.watchedLabel == null }?.trackingTarget()

    private fun NextEpisodeUiModel.withWatchedLabel(markedEpisodeIds: Set<Long>): NextEpisodeUiModel =
        if (episodeId in markedEpisodeIds) {
            copy(watchedLabel = localizer.watchedLabel(episodeCode(seasonNumber, episodeNumber), episodeTitle))
        } else {
            this
        }

    private fun NextEpisodeUiModel.trackingTarget(): EpisodeTrackingTarget = EpisodeTrackingTarget(
        showId = showId,
        seasonId = seasonId,
        episodeId = episodeId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        isWatched = false,
        hasAired = true,
        isShowFollowed = true,
        canOpenSeason = true,
        canOpenShow = true,
    )
}

private fun UpNextResult.keepOrderOf(previous: UpNextResult): UpNextResult {
    if (sortOption != previous.sortOption) return this

    val places = previous.episodes.withIndex().associate { (place, episode) -> episode.showId to place }
    val (known, new) = episodes.withIndex().partition { it.value.showId in places }
    val ordered = known.map { it.value }.sortedBy { places.getValue(it.showId) }.toMutableList()
    new.forEach { (place, episode) -> ordered.add(place.coerceAtMost(ordered.size), episode) }
    return copy(episodes = ordered)
}

private fun EpisodeCardStyle.toDiscoverCardStyle(): DiscoverCardStyle = when (this) {
    EpisodeCardStyle.DETAILED -> DiscoverCardStyle.Detailed
    EpisodeCardStyle.COMPACT -> DiscoverCardStyle.Compact
    EpisodeCardStyle.POSTER -> DiscoverCardStyle.Poster
}

private fun UpNextEpisode.toUiModel(dateTimeProvider: DateTimeProvider): NextEpisodeUiModel {
    return NextEpisodeUiModel(
        showId = showId,
        showName = showName,
        imageUrl = stillPath ?: showPoster,
        episodeId = episodeId,
        episodeTitle = episodeName ?: "",
        episodeNumberFormatted = "S${seasonNumber}E$episodeNumber",
        seasonId = seasonId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        runtime = runtime?.let(::runtimeLabel),
        overview = overview ?: "",
        isNew = false,
        rating = rating?.let(::episodeScore),
        voteCount = voteCount,
        airDate = firstAired?.let(dateTimeProvider::formatAirDate),
    )
}
