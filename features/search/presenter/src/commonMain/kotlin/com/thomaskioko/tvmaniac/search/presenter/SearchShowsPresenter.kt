package com.thomaskioko.tvmaniac.search.presenter

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.thomaskioko.tvmaniac.core.base.ActivityScope
import com.thomaskioko.tvmaniac.core.base.extensions.asValue
import com.thomaskioko.tvmaniac.core.base.extensions.coroutineScope
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.core.view.ObservableLoadingCounter
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.core.view.UiMessageManager
import com.thomaskioko.tvmaniac.core.view.collectStatus
import com.thomaskioko.tvmaniac.domain.genre.FetchGenreContentInteractor
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.search.api.SearchRepository
import com.thomaskioko.tvmaniac.search.nav.SearchRoute
import com.thomaskioko.tvmaniac.search.presenter.model.toGenreShowCategory
import com.thomaskioko.tvmaniac.search.presenter.model.toGenreShowsListType
import com.thomaskioko.tvmaniac.search.presenter.model.toSearchGenreCategory
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import dev.zacsweers.metro.Inject
import io.github.thomaskioko.codegen.annotations.DestinationKind
import io.github.thomaskioko.codegen.annotations.NavDestination
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEARCH_SOURCE_ID = "Search"
private const val LOG_TAG = "SearchShowsPresenter"

private fun String.isSearchable(): Boolean = trim().length >= SearchShowState.SEARCH_QUERY_LENGTH

@NavDestination(
    route = SearchRoute::class,
    parentScope = ActivityScope::class,
    kind = DestinationKind.SCREEN,
)
@Inject
public class SearchShowsPresenter internal constructor(
    componentContext: ComponentContext,
    private val navigator: Navigator,
    private val mapper: Mapper,
    private val searchRepository: SearchRepository,
    private val genreRepository: GenreRepository,
    private val fetchGenreContentInteractor: FetchGenreContentInteractor,
    private val errorToStringMapper: ErrorToStringMapper,
    private val logger: Logger,
) : ComponentContext by componentContext {

    private val coroutineScope = coroutineScope()

    private val presenterInstance = instanceKeeper.getOrCreate { PresenterInstance() }
    public val state: StateFlow<SearchShowState> = presenterInstance.state

    public val stateValue: Value<SearchShowState> = state.asValue(coroutineScope)

    init {
        presenterInstance.init()
    }

    public fun dispatch(action: SearchShowAction) {
        presenterInstance.dispatch(action)
    }

    internal inner class PresenterInstance : InstanceKeeper.Instance {
        private var isInitialized = false
        private val genreLoadingState = ObservableLoadingCounter()
        private val searchMessages = MutableStateFlow(UiMessageManager())
        private val genreMessages = MutableStateFlow(UiMessageManager())
        private val _state: MutableStateFlow<SearchShowState> =
            MutableStateFlow(SearchShowState.Empty)
        val state: StateFlow<SearchShowState> = combine(
            genreRepository.observeGenresWithShowRows(),
            genreRepository.observeGenreShowCategory().map { it.toSearchGenreCategory() },
            genreLoadingState.observable,
            combine(
                searchMessages.flatMapLatest { it.message },
                genreMessages.flatMapLatest { it.message },
                ::Pair,
            ),
            _state,
        ) { result, category, isLoading, (searchMessage, genreMessage), currentState ->
            currentState.copy(
                isRefreshing = isLoading,
                message = searchMessage ?: genreMessage.takeUnless { currentState.query.isSearchable() },
                genreRows = mapper.toGenreRows(result),
                selectedCategory = category,
                categoryTitle = mapper.categoryTitle(),
                categories = mapper.toCategoryItems(),
            )
        }
            .stateIn(
                scope = coroutineScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = SearchShowState.Empty,
            )

        private var resultsQuery: String = ""
        private var submitJob: Job? = null

        private val queryFlow = MutableSharedFlow<String>(
            replay = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
            extraBufferCapacity = 1,
        )

        fun init() {
            if (isInitialized) return
            isInitialized = true

            coroutineScope.launch {
                launch { observeCategoryChanges() }
                launch { observeLocalResults() }
                launch { fetchSearchQuery() }
                launch { observeRecentSearches() }
            }
        }

        fun dispatch(action: SearchShowAction) {
            when (action) {
                BackClicked -> navigator.navigateBack()

                is MessageShown -> {
                    coroutineScope.launch {
                        searchMessages.value.clearMessage(action.id)
                        genreMessages.value.clearMessage(action.id)
                    }
                }

                ReloadShowContent -> if (state.value.query.isSearchable()) {
                    retrySearch()
                } else {
                    fetchGenreContent(
                        category = state.value.selectedCategory.toGenreShowCategory(),
                        forceRefresh = true,
                    )
                }

                ClearQuery -> {
                    coroutineScope.launch { resetSearch() }
                }

                is CategoryChanged -> {
                    coroutineScope.launch { genreRepository.saveGenreShowCategory(action.category.toGenreShowCategory()) }
                }

                is QueryChanged -> handleQueryChange(action.query)
                SearchSubmitted -> submitQuery()
                is RecentSearchClicked -> handleQueryChange(action.query)
                ClearRecentSearches -> coroutineScope.launch { searchRepository.clearRecentSearches() }
                is SearchShowClicked -> {
                    coroutineScope.launch { saveRecentSearch() }
                    navigator.navigateTo(ShowDetailsRoute(ShowDetailsParam(showId = action.showId)))
                }
                is GenreMoreClicked -> navigator.navigateTo(
                    GenreShowsRoute(
                        GenreShowsParam(
                            slug = action.slug,
                            name = action.name,
                            category = state.value.selectedCategory.toGenreShowsListType(),
                        ),
                    ),
                )
            }
        }

        private suspend fun observeRecentSearches() {
            searchRepository.observeRecentSearches().collect { queries ->
                _state.update { it.copy(recentSearches = queries.toImmutableList()) }
            }
        }

        private suspend fun saveRecentSearch() {
            val query = state.value.query
            if (query.isSearchable()) searchRepository.saveRecentSearch(query)
        }

        private suspend fun observeCategoryChanges() {
            genreRepository.observeGenreShowCategory()
                .distinctUntilChanged()
                .collect { category ->
                    fetchGenreContent(category = category, loadingCounter = ObservableLoadingCounter())
                }
        }

        private fun fetchGenreContent(
            category: GenreShowCategory,
            forceRefresh: Boolean = false,
            loadingCounter: ObservableLoadingCounter = genreLoadingState,
        ) {
            val messages = UiMessageManager()
            genreMessages.value = messages
            coroutineScope.launch {
                fetchGenreContentInteractor(FetchGenreContentInteractor.Params(category, forceRefresh))
                    .collectStatus(
                        counter = loadingCounter,
                        logger = logger,
                        uiMessageManager = messages,
                        sourceId = "Genre Content",
                        errorToStringMapper = errorToStringMapper,
                        errorAction = ErrorAction.LoadShows,
                    )
            }
        }

        private suspend fun observeLocalResults() {
            queryFlow
                .distinctUntilChanged()
                .debounce(SearchShowState.LOCAL_SUGGESTION_DEBOUNCE)
                .flatMapLatest { query ->
                    if (query.isSearchable()) {
                        searchRepository.observeSearchResults(query).map { query to it }
                    } else {
                        flowOf(query to emptyList())
                    }
                }
                .catch { error ->
                    logger.error(LOG_TAG, "Search failed", error, mapOf(CrashReportKeys.SOURCE to SEARCH_SOURCE_ID))
                    searchMessages.value.emitMessage(
                        UiMessage(
                            message = errorToStringMapper.mapError(error, ErrorAction.Search),
                            sourceId = SEARCH_SOURCE_ID,
                        ),
                    )
                }
                .collect { (query, results) -> handleSearchResults(query, results) }
        }

        private suspend fun fetchSearchQuery() {
            queryFlow
                .distinctUntilChanged()
                .debounce(SearchShowState.NETWORK_DEBOUNCE)
                .flatMapLatest { query ->
                    if (query.isSearchable()) {
                        searchNetwork(query)
                    } else {
                        emptyFlow()
                    }
                }
                .collect()
        }

        private fun searchNetwork(query: String, forceRefresh: Boolean = false): Flow<Unit> {
            val messages = UiMessageManager()
            return flow {
                searchMessages.value = messages
                _state.update { it.copy(isUpdating = true) }
                searchRepository.search(query, forceRefresh)
                val results = searchRepository.observeSearchResults(query).first()
                resultsQuery = query
                _state.update { it.copy(isUpdating = false, searchResults = mapper.toShowList(results)) }
                emit(Unit)
            }
                .catch { error ->
                    logger.error(LOG_TAG, "Search failed", error, mapOf(CrashReportKeys.SOURCE to SEARCH_SOURCE_ID))
                    _state.update { it.copy(isUpdating = false) }
                    messages.emitMessage(
                        UiMessage(
                            message = errorToStringMapper.mapError(error, ErrorAction.Search),
                            sourceId = SEARCH_SOURCE_ID,
                        ),
                    )
                }
        }

        private fun submitQuery() {
            val query = state.value.query
            if (!query.isSearchable()) return
            submitJob?.cancel()
            submitJob = coroutineScope.launch {
                saveRecentSearch()
                searchNetwork(query, forceRefresh = true).collect()
            }
        }

        private fun retrySearch() {
            submitJob?.cancel()
            submitJob = coroutineScope.launch {
                searchNetwork(state.value.query, forceRefresh = true).collect()
            }
        }

        private fun handleQueryChange(query: String) {
            submitJob?.cancel()
            coroutineScope.launch {
                if (query.isSearchable()) {
                    _state.update { it.copy(query = query, isUpdating = true) }
                    queryFlow.emit(query)
                } else {
                    resetSearch(query)
                }
            }
        }

        private suspend fun resetSearch(query: String = "") {
            submitJob?.cancel()
            searchMessages.value = UiMessageManager()
            _state.update { it.copy(query = query, isUpdating = false, searchResults = persistentListOf()) }
            queryFlow.emit(query)
        }

        private fun handleSearchResults(query: String, shows: List<ShowEntity>) {
            val keepPreviousResults = shows.isEmpty() && query != resultsQuery && state.value.isUpdating
            if (keepPreviousResults) return
            resultsQuery = query
            _state.update { it.copy(searchResults = mapper.toShowList(shows)) }
        }
    }
}
