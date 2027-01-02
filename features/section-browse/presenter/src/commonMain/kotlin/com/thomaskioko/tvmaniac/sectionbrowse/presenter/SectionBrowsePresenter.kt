package com.thomaskioko.tvmaniac.sectionbrowse.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.thomaskioko.tvmaniac.core.base.ActivityScope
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
import com.thomaskioko.tvmaniac.core.view.onEachStatus
import com.thomaskioko.tvmaniac.domain.discover.FetchSectionRowInteractor
import com.thomaskioko.tvmaniac.domain.discover.ObserveSectionRowsInteractor
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRow
import com.thomaskioko.tvmaniac.domain.discover.model.SectionRowKey
import com.thomaskioko.tvmaniac.domain.genre.FetchGenresInteractor
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.moreshows.nav.MoreShowsRoute
import com.thomaskioko.tvmaniac.moreshows.nav.UpcomingMonthRoute
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.sectionbrowse.nav.SectionBrowseRoute
import com.thomaskioko.tvmaniac.sectionbrowse.nav.model.BrowseSection
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionBrowseLabels
import com.thomaskioko.tvmaniac.sectionbrowse.presenter.model.SectionIcon
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.util.api.DateTimeProvider
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import com.thomaskioko.tvmaniac.util.api.formatDay
import com.thomaskioko.tvmaniac.util.api.formatMonth
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@NavDestination(
    route = SectionBrowseRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@AssistedInject
public class SectionBrowsePresenter internal constructor(
    componentContext: ComponentContext,
    @Assisted private val section: BrowseSection,
    private val navigator: Navigator,
    private val observeSectionRowsInteractor: ObserveSectionRowsInteractor,
    private val fetchSectionRowInteractor: FetchSectionRowInteractor,
    private val fetchGenresInteractor: FetchGenresInteractor,
    private val localizer: Localizer,
    private val formatterUtil: FormatterUtil,
    private val dateTimeProvider: DateTimeProvider,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()
    private val messages = UiMessageManager()
    private val loadCounter = ObservableLoadingCounter()
    private val refreshCounter = ObservableLoadingCounter()
    private val rowLoads = MutableStateFlow<Map<String, SectionRowLoad>>(emptyMap())
    private val hasGenreRows = section != BrowseSection.COMING_SOON
    private val genresLoad = MutableStateFlow(if (hasGenreRows) SectionRowLoad.Loading else SectionRowLoad.Loaded)
    private val rowsInFlight = mutableMapOf<String, Job>()
    private var genresInFlight: Job? = null
    private var refreshInFlight: Job? = null
    private val visibleRows = MutableSharedFlow<List<String>>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val initialState = SectionBrowseState(
        title = localizer.getString(section.titleKey()),
        subtitle = localizer.getString(
            if (hasGenreRows) StringResourceKey.LabelSectionByGenre else StringResourceKey.LabelSectionByMonth,
        ),
        icon = if (hasGenreRows) SectionIcon.GENRE else SectionIcon.MONTH,
        labels = SectionBrowseLabels(
            seeAll = localizer.getString(StringResourceKey.BtnSeeAll),
            retry = localizer.getString(StringResourceKey.GenericRetry),
            back = localizer.getString(StringResourceKey.CdBack),
        ),
    )

    private val refreshes = MutableStateFlow(0)
    private val storedRows: StateFlow<List<SectionRow>?> = refreshes.flatMapLatest { observeSectionRowsInteractor.flow }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = null,
    )

    init {
        observeSectionRowsInteractor(section.toSectionKind())
        if (hasGenreRows) {
            loadRow(SectionRowKey.All)
            coroutineScope.launch {
                loadFirstGenre()
                loadGenres()
            }
        } else {
            coroutineScope.launch { latestRows().take(FIRST_ROWS).forEach { loadRowOnce(it.key) } }
        }
        loadVisibleRows()
    }

    public val state: StateFlow<SectionBrowseState> = combine(
        storedRows.filterNotNull(),
        rowLoads,
        genresLoad,
        refreshCounter.observable,
        messages.message,
    ) { rows, loads, genres, isRefreshing, message ->
        val hasGenres = rows.any { it.key is SectionRowKey.Genre }
        val shownRows = rows.withoutEmptyLoadedRows(loads)
        initialState.copy(
            headerImageUrl = shownRows.firstOrNull()?.shows?.firstOrNull()?.backdropPath,
            rows = shownRows.toRowModels(
                loads = loads,
                allTitle = localizer.getString(StringResourceKey.LabelSectionAll),
                formatMonth = { formatterUtil.formatMonth(it, today = dateTimeProvider.todayAsIsoDate(), languageTag = languageTag()) },
                formatDay = { formatterUtil.formatDay(it, languageTag = languageTag()) },
            ),
            isLoadingRows = !hasGenres && genres == SectionRowLoad.Loading,
            loadError = (genres as? SectionRowLoad.Failed)?.message?.takeIf { !hasGenres },
            isRefreshing = isRefreshing,
            message = message,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = initialState,
    )

    public val stateValue: Value<SectionBrowseState> = state.asValue(coroutineScope)

    public fun dispatch(action: SectionBrowseAction) {
        when (action) {
            is VisibleRowsChanged -> visibleRows.tryEmit(action.ids)
            is RowRetryClicked -> withRow(action.id) { loadRow(it) }
            is RowSeeAllClicked -> withRow(action.id) { openFullList(it) }
            is SectionShowClicked -> navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
            SectionBackClicked -> navigator.navigateBack()
            RefreshSection -> coroutineScope.launch { refresh() }
            RetrySection -> retryPage()
            is SectionMessageShown -> messages.clearMessagesLike(action.id, state.value.message)
        }
    }

    public suspend fun refresh() {
        val refresh = refreshInFlight?.takeIf { it.isActive } ?: coroutineScope.launch { refreshRows() }
        refreshInFlight = refresh
        refresh.join()
    }

    private fun openFullList(key: SectionRowKey) {
        when (key) {
            SectionRowKey.All -> navigator.navigateTo(MoreShowsRoute(section.toCategory().id))
            is SectionRowKey.Genre -> navigator.navigateTo(
                GenreShowsRoute(GenreShowsParam(slug = key.slug, name = key.name, category = section.toGenreShowsListType())),
            )
            is SectionRowKey.Month -> navigator.navigateTo(UpcomingMonthRoute(key.isoMonth))
        }
    }

    private suspend fun loadFirstGenre() {
        latestRows().firstOrNull { it.key is SectionRowKey.Genre }?.let { loadRowOnce(it.key) }
    }

    private fun loadVisibleRows() {
        coroutineScope.launch {
            visibleRows.debounce(VISIBLE_ROWS_WAIT).collect { ids ->
                val shownRows = storedRows.filterNotNull().first().withoutEmptyLoadedRows(rowLoads.value)
                val lastVisible = shownRows.indexOfLast { it.key.id in ids }
                shownRows
                    .filterIndexed { index, row -> row.key.id in ids || (lastVisible >= 0 && index == lastVisible + 1) }
                    .forEach { loadRowOnce(it.key) }
            }
        }
    }

    private fun retryPage() {
        if (hasGenreRows && genresLoad.value != SectionRowLoad.Loading) loadGenres()
        coroutineScope.launch {
            latestRows().filter { rowLoads.value[it.key.id] is SectionRowLoad.Failed }.forEach { loadRow(it.key) }
        }
    }

    private suspend fun refreshRows() {
        refreshes.update { it + 1 }
        val loadedIds = rowLoads.value.filterValues { it != SectionRowLoad.Loading }.keys
        if (genresLoad.value is SectionRowLoad.Failed) loadGenres()
        latestRows().filter { it.key.id in loadedIds }.forEach { loadRow(it.key, forceRefresh = true) }
        (rowsInFlight.values + listOfNotNull(genresInFlight)).joinAll()
    }

    private fun loadRowOnce(key: SectionRowKey) {
        if (key.id !in rowLoads.value) loadRow(key)
    }

    private fun loadRow(key: SectionRowKey, forceRefresh: Boolean = false) {
        if (key.id in rowsInFlight) return
        if (!forceRefresh) setRowLoad(key, SectionRowLoad.Loading)
        val load = coroutineScope.launch {
            fetchSectionRowInteractor(FetchSectionRowInteractor.Params(section.toSectionKind(), key, forceRefresh))
                .collectLoad(
                    counter = if (forceRefresh) refreshCounter else loadCounter,
                    isEmpty = { rows -> rows.none { it.key == key && it.shows.isNotEmpty() } },
                    onLoad = { setRowLoad(key, it) },
                )
        }
        rowsInFlight[key.id] = load
        load.invokeOnCompletion { rowsInFlight.remove(key.id) }
    }

    private fun loadGenres() {
        genresLoad.value = SectionRowLoad.Loading
        genresInFlight = coroutineScope.launch {
            fetchGenresInteractor(false).collectLoad(
                counter = loadCounter,
                isEmpty = { rows -> rows.none { it.key is SectionRowKey.Genre } },
                onLoad = { genresLoad.value = it },
            )
            loadFirstGenre()
        }
    }

    private suspend fun Flow<InvokeStatus>.collectLoad(
        counter: ObservableLoadingCounter,
        isEmpty: (List<SectionRow>) -> Boolean,
        onLoad: (SectionRowLoad) -> Unit,
    ) {
        onEachStatus(counter = counter, logger = logger, sourceId = SOURCE_ID).collect { status ->
            when (status) {
                InvokeStarted -> Unit
                InvokeSuccess -> {
                    if (!isEmpty(latestRows())) withTimeoutOrNull(STORED_ROWS_WAIT) { storedRows.filterNotNull().first { !isEmpty(it) } }
                    onLoad(SectionRowLoad.Loaded)
                }
                is InvokeError -> {
                    val message = errorToStringMapper.mapError(status.throwable, ErrorAction.LoadShows)
                    if (!isEmpty(latestRows())) messages.emitMessageIfAbsent(UiMessage(message = message, sourceId = SOURCE_ID))
                    onLoad(SectionRowLoad.Failed(message))
                }
            }
        }
    }

    private fun setRowLoad(key: SectionRowKey, load: SectionRowLoad) {
        rowLoads.update { it + (key.id to load) }
    }

    private fun withRow(id: String, block: (SectionRowKey) -> Unit) {
        coroutineScope.launch {
            storedRows.filterNotNull().first().firstOrNull { it.key.id == id }?.let { block(it.key) }
        }
    }

    private suspend fun latestRows(): List<SectionRow> = observeSectionRowsInteractor.flow.first()

    private fun languageTag(): String = localizer.getString(StringResourceKey.LanguageTag)

    private fun BrowseSection.titleKey(): StringResourceKey = when (this) {
        BrowseSection.TRENDING -> StringResourceKey.LabelDiscoverTrendingToday
        BrowseSection.POPULAR -> StringResourceKey.LabelDiscoverPopular
        BrowseSection.TOP_RATED -> StringResourceKey.LabelDiscoverTopRated
        BrowseSection.COMING_SOON -> StringResourceKey.LabelDiscoverUpcoming
    }

    @AssistedFactory
    public fun interface Factory {
        public fun create(section: BrowseSection): SectionBrowsePresenter
    }

    private companion object {
        private const val SOURCE_ID = "Section"
        private const val FIRST_ROWS = 2
        private val VISIBLE_ROWS_WAIT = 250.milliseconds
        private val STORED_ROWS_WAIT = 1.seconds
    }
}
