package com.thomaskioko.tvmaniac.discover.presenter.catalog

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.accountmanager.api.AccountManager
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.combine
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.data.popularshows.api.PopularShowsInteractor
import com.thomaskioko.tvmaniac.data.upcomingshows.api.UpcomingShowsInteractor
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.api.DiscoverSection
import com.thomaskioko.tvmaniac.discover.api.TrendingShowsInteractor
import com.thomaskioko.tvmaniac.discover.nav.DiscoverRoot
import com.thomaskioko.tvmaniac.discover.nav.scope.DiscoverChildScope
import com.thomaskioko.tvmaniac.discover.presenter.toShowList
import com.thomaskioko.tvmaniac.discover.presenter.toUpcomingShowList
import com.thomaskioko.tvmaniac.domain.discover.ObservePopularShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTopRatedShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveTrendingShowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveUpcomingShowsInteractor
import com.thomaskioko.tvmaniac.domain.genre.GenreShowsInteractor
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.sectionbrowse.nav.SectionBrowseRoute
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.Category
import com.thomaskioko.tvmaniac.topratedshows.data.api.TopRatedShowsInteractor
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.ChildPresenter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

private const val START_DATE_SKELETON = "MMMd"

@ChildPresenter(scope = DiscoverChildScope::class, parentScope = DiscoverRoot::class)
@Inject
public class DiscoverCatalogPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val observeTrendingShowsInteractor: ObserveTrendingShowsInteractor,
    private val observeUpcomingShowsInteractor: ObserveUpcomingShowsInteractor,
    private val observePopularShowsInteractor: ObservePopularShowsInteractor,
    private val observeTopRatedShowsInteractor: ObserveTopRatedShowsInteractor,
    private val trendingShowsInteractor: TrendingShowsInteractor,
    private val upcomingShowsInteractor: UpcomingShowsInteractor,
    private val popularShowsInteractor: PopularShowsInteractor,
    private val topRatedShowsInteractor: TopRatedShowsInteractor,
    private val genreShowsInteractor: GenreShowsInteractor,
    private val accountManager: AccountManager,
    private val datastoreRepository: DatastoreRepository,
    private val localizer: Localizer,
    private val formatterUtil: FormatterUtil,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val trendingLoadingState = ObservableLoadingCounter()
    private val upcomingLoadingState = ObservableLoadingCounter()
    private val popularLoadingState = ObservableLoadingCounter()
    private val topRatedLoadingState = ObservableLoadingCounter()
    private val genreLoadingState = ObservableLoadingCounter()
    private val latestLoadMessages = MutableStateFlow(UiMessageManager())

    init {
        observeTrendingShowsInteractor(Unit)
        observeUpcomingShowsInteractor(Unit)
        observePopularShowsInteractor(Unit)
        observeTopRatedShowsInteractor(Unit)
        fetchShows()
        observeAuthState()
    }

    public val state: StateFlow<DiscoverCatalogState> = combine(
        trendingLoadingState.observable,
        upcomingLoadingState.observable,
        popularLoadingState.observable,
        topRatedLoadingState.observable,
        observeTrendingShowsInteractor.flow,
        observeUpcomingShowsInteractor.flow,
        observePopularShowsInteractor.flow,
        observeTopRatedShowsInteractor.flow,
        latestLoadMessages.flatMapLatest { it.message },
        datastoreRepository.observeHiddenDiscoverSections(),
    ) { trendingUpdating, upcomingUpdating, popularUpdating, topRatedUpdating,
        trending, upcoming, popular, topRated, message, hiddenSections,
        ->
        DiscoverCatalogState(
            isInitial = false,
            loading = trendingUpdating || upcomingUpdating || popularUpdating || topRatedUpdating,
            trendingShows = trending.toShowList(),
            upcomingShows = upcoming.toUpcomingShowList(::formatStartDate),
            popularShows = popular.toShowList(),
            topRatedShows = topRated.toShowList(),
            trendingTitle = localizer.getString(StringResourceKey.LabelDiscoverTrendingToday),
            upcomingTitle = localizer.getString(StringResourceKey.LabelDiscoverUpcoming),
            popularTitle = localizer.getString(StringResourceKey.LabelDiscoverPopular),
            topRatedTitle = localizer.getString(StringResourceKey.LabelDiscoverTopRated),
            trendingVisible = DiscoverSection.TRENDING_TODAY !in hiddenSections,
            upcomingVisible = DiscoverSection.UPCOMING !in hiddenSections,
            popularVisible = DiscoverSection.POPULAR !in hiddenSections,
            topRatedVisible = DiscoverSection.TOP_RATED !in hiddenSections,
            message = message,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = DiscoverCatalogState(),
    )

    public val stateValue: Value<DiscoverCatalogState> = state.asValue(coroutineScope)

    public fun dispatch(action: DiscoverCatalogAction) {
        when (action) {
            is CatalogShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            TrendingMoreClicked -> navigator.navigateTo(SectionBrowseRoute(BrowseSection.TRENDING))
            UpcomingMoreClicked -> navigator.navigateTo(MoreShowsRoute(Category.UPCOMING.id))
            PopularMoreClicked -> navigator.navigateTo(SectionBrowseRoute(BrowseSection.POPULAR))
            TopRatedMoreClicked -> navigator.navigateTo(SectionBrowseRoute(BrowseSection.TOP_RATED))
        }
    }

    public fun refresh() {
        fetchShows(forceRefresh = true)
    }

    public fun clearMessage(id: Long, shown: UiMessage?) {
        latestLoadMessages.value.clearMessagesLike(id, shown)
    }

    private fun formatStartDate(isoDate: String): String? = LocalDate.Formats.ISO.parseOrNull(isoDate)?.let { date ->
        formatterUtil.formatLocalizedDate(
            epochMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            skeleton = START_DATE_SKELETON,
            languageTag = localizer.getString(StringResourceKey.LanguageTag),
        )
    }

    private fun observeAuthState() {
        coroutineScope.launch {
            accountManager.isConnected
                .drop(1)
                .distinctUntilChanged()
                .filter { it }
                .collect { fetchShows(forceRefresh = true) }
        }
    }

    private fun fetchShows(forceRefresh: Boolean = false) {
        val loadMessages = UiMessageManager()
        latestLoadMessages.value = loadMessages
        coroutineScope.launch {
            genreShowsInteractor(forceRefresh)
                .collectStatus(
                    counter = genreLoadingState,
                    logger = logger,
                    uiMessageManager = loadMessages,
                    sourceId = "Genres",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShows,
                )
        }
        coroutineScope.launch {
            trendingShowsInteractor(forceRefresh)
                .collectStatus(
                    counter = trendingLoadingState,
                    logger = logger,
                    uiMessageManager = loadMessages,
                    sourceId = "Trending Shows",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShows,
                )
        }
        coroutineScope.launch {
            upcomingShowsInteractor(forceRefresh)
                .collectStatus(
                    counter = upcomingLoadingState,
                    logger = logger,
                    uiMessageManager = loadMessages,
                    sourceId = "Upcoming Shows",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShows,
                )
        }
        coroutineScope.launch {
            popularShowsInteractor(forceRefresh)
                .collectStatus(
                    counter = popularLoadingState,
                    logger = logger,
                    uiMessageManager = loadMessages,
                    sourceId = "Popular Shows",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShows,
                )
        }
        coroutineScope.launch {
            topRatedShowsInteractor(forceRefresh)
                .collectStatus(
                    counter = topRatedLoadingState,
                    logger = logger,
                    uiMessageManager = loadMessages,
                    sourceId = "Top Rated Shows",
                    errorToStringMapper = errorToStringMapper,
                    errorAction = ErrorAction.LoadShows,
                )
        }
    }
}
