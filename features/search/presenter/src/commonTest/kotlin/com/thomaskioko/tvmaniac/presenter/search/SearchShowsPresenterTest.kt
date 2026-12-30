package com.thomaskioko.tvmaniac.presenter.search

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.CrashReportKeys
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.domain.genre.FetchGenreContentInteractor
import com.thomaskioko.tvmaniac.genre.FakeGenreRepository
import com.thomaskioko.tvmaniac.genre.GenreRepository
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory
import com.thomaskioko.tvmaniac.genre.model.GenreWithShowsEntity
import com.thomaskioko.tvmaniac.genre.model.TraktGenreEntity
import com.thomaskioko.tvmaniac.genreshows.nav.GenreShowsRoute
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsListType
import com.thomaskioko.tvmaniac.genreshows.nav.model.GenreShowsParam
import com.thomaskioko.tvmaniac.i18n.StringResourceKey
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.search.presenter.CategoryChanged
import com.thomaskioko.tvmaniac.search.presenter.ClearQuery
import com.thomaskioko.tvmaniac.search.presenter.ClearRecentSearches
import com.thomaskioko.tvmaniac.search.presenter.GenreMoreClicked
import com.thomaskioko.tvmaniac.search.presenter.Mapper
import com.thomaskioko.tvmaniac.search.presenter.QueryChanged
import com.thomaskioko.tvmaniac.search.presenter.RecentSearchClicked
import com.thomaskioko.tvmaniac.search.presenter.ReloadShowContent
import com.thomaskioko.tvmaniac.search.presenter.SearchShowClicked
import com.thomaskioko.tvmaniac.search.presenter.SearchShowState
import com.thomaskioko.tvmaniac.search.presenter.SearchShowsPresenter
import com.thomaskioko.tvmaniac.search.presenter.SearchSubmitted
import com.thomaskioko.tvmaniac.search.presenter.SearchUiState
import com.thomaskioko.tvmaniac.search.presenter.model.CategoryItem
import com.thomaskioko.tvmaniac.search.presenter.model.GenreRowModel
import com.thomaskioko.tvmaniac.search.presenter.model.SearchGenreCategory
import com.thomaskioko.tvmaniac.search.presenter.model.ShowItem
import com.thomaskioko.tvmaniac.search.testing.FakeSearchRepository
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import com.thomaskioko.tvmaniac.shows.api.model.ShowEntity
import com.thomaskioko.tvmaniac.util.testing.FakeFormatterUtil
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class SearchShowsPresenterTest {
    private val testDispatcher = StandardTestDispatcher()
    private val logger = FakeLogger()
    private val fakeSearchRepository = FakeSearchRepository()
    private val genreRepository = FakeGenreRepository()
    private val fakeLocalizer = FakeLocalizer()
    private lateinit var presenter: SearchShowsPresenter

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        presenter = buildPresenter()
    }

    @AfterTest
    fun after() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should settle without refreshing given the presenter opens`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            awaitItem() shouldBe settledState()
        }
    }

    @Test
    fun `should return initial state when query is blank`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            awaitItem() shouldBe settledState()

            presenter.dispatch(QueryChanged(""))
            expectNoEvents()
        }
    }

    @Test
    fun `should return empty state when genre rows are empty`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(emptyList())

            awaitItem() shouldBe settledState()
        }
    }

    @Test
    fun `should return genre rows when genre content is available`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsList())

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )
        }
    }

    @Test
    fun `should not trigger search given query below minimum length`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            presenter.dispatch(QueryChanged("t"))

            awaitItem() shouldBe settledState(query = "t")
        }
    }

    @Test
    fun `should return empty state when query is valid and results are empty`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsList())
            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )

            presenter.dispatch(QueryChanged("test"))
            fakeSearchRepository.setSearchResult("test", emptyList())
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
            )
        }
    }

    @Test
    fun `should show loading state when query is valid and updating with no results`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsList())

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )

            presenter.dispatch(QueryChanged("loki"))

            awaitItem().uiState shouldBe SearchUiState.SearchLoading
        }
    }

    @Test
    fun `should return loading state with previous results when query changes`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsList())

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )

            presenter.dispatch(QueryChanged("test"))
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
            )

            fakeSearchRepository.setSearchResult("test", createDiscoverShowList())

            awaitItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
                searchResults = uiModelList(),
            )
        }
    }

    @Test
    fun `should handle transition from valid to short query to empty query`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(emptyList())

            awaitItem() shouldBe settledState()

            presenter.dispatch(QueryChanged("test"))
            fakeSearchRepository.setSearchResult("test", emptyList())
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(query = "test")

            presenter.dispatch(QueryChanged("t"))

            awaitItem() shouldBe settledState(query = "t")

            presenter.dispatch(QueryChanged(""))

            awaitItem() shouldBe settledState(
                query = "",
                searchResults = persistentListOf(),
            )
        }
    }

    @Test
    fun `should handle transition from short to valid query`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            presenter.dispatch(QueryChanged("a"))

            awaitItem() shouldBe settledState(query = "a")

            presenter.dispatch(QueryChanged("abc"))
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(query = "abc")

            fakeSearchRepository.setSearchResult("abc", createDiscoverShowList())

            awaitItem() shouldBe settledState(
                query = "abc",
                searchResults = uiModelList(),
            )
        }
    }

    @Test
    fun `should handle empty short and valid query transitions correctly`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            presenter.dispatch(QueryChanged(""))
            expectNoEvents()

            presenter.dispatch(QueryChanged("a"))

            awaitItem() shouldBe settledState(query = "a")

            presenter.dispatch(QueryChanged("test"))
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(query = "test")

            fakeSearchRepository.setSearchResult("test", createDiscoverShowList())

            awaitItem() shouldBe settledState(
                query = "test",
                searchResults = uiModelList(),
            )

            presenter.dispatch(QueryChanged(""))

            awaitItem() shouldBe settledState(
                query = "",
                searchResults = persistentListOf(),
            )
        }
    }

    @Test
    fun `should update state when on clear query and genre rows are available`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )

            presenter.dispatch(QueryChanged("test"))
            skipItems(1) // Skip immediate query state update with isUpdating=true

            awaitItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
            )

            fakeSearchRepository.setSearchResult("test", createDiscoverShowList())

            awaitItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
                searchResults = uiModelList(),
            )

            presenter.dispatch(ClearQuery)

            awaitItem() shouldBe settledState(
                query = "",
                searchResults = persistentListOf(),
                genreRows = genreRowModelList(),
            )
        }
    }

    @Test
    fun `should clear results and return to genres when query is backspaced below minimum length`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            presenter.dispatch(QueryChanged("test"))
            fakeSearchRepository.setSearchResult("test", createDiscoverShowList())
            advanceUntilIdle()
            expectMostRecentItem() shouldBe settledState(
                query = "test",
                genreRows = genreRowModelList(),
                searchResults = uiModelList(),
            )

            presenter.dispatch(QueryChanged("t"))
            advanceUntilIdle()
            expectMostRecentItem() shouldBe settledState(
                query = "t",
                genreRows = genreRowModelList(),
            )
        }
    }

    @Test
    fun `should return to browsing genres when query is cleared after a search error`() = runTest {
        fakeSearchRepository.setSearchError(IllegalStateException("Network error"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            presenter.dispatch(QueryChanged("test"))
            advanceUntilIdle()
            expectMostRecentItem().uiState.shouldBeInstanceOf<SearchUiState.Error>()
            logger.recordedErrors.first().throwable.message shouldBe "Network error"
            logger.recordedErrors.first().keys shouldBe mapOf(CrashReportKeys.SOURCE to "Search")

            presenter.dispatch(ClearQuery)
            advanceUntilIdle()
            expectMostRecentItem() shouldBe settledState(genreRows = genreRowModelList())
        }
    }

    @Test
    fun `should update selected category when category is changed`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsList())

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
            )

            genreRepository.setGenreShowCategory(GenreShowCategory.TRENDING)

            awaitItem() shouldBe settledState(
                genreRows = genreRowModelList(),
                selectedCategory = SearchGenreCategory.Trending,
            )
        }
    }

    @Test
    fun `should navigate to genre shows with the selected category given a genre more is clicked`() = runTest {
        val testNavigator = TestNavigator()
        val genreMorePresenter = buildPresenter(navigator = testNavigator)
        genreRepository.setGenreShowCategory(GenreShowCategory.TRENDING)

        genreMorePresenter.state.test {
            var state = awaitItem()
            while (state.selectedCategory != SearchGenreCategory.Trending) {
                state = awaitItem()
            }
            cancelAndIgnoreRemainingEvents()
        }

        testNavigator.test {
            genreMorePresenter.dispatch(GenreMoreClicked(slug = "drama", name = "Drama"))

            awaitNavigateTo(
                GenreShowsRoute(GenreShowsParam(slug = "drama", name = "Drama", category = GenreShowsListType.TRENDING)),
            )
        }
    }

    @Test
    fun `should display category-specific genre rows when filter changes`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty

            setGenreRows(createGenreWithShowsForCategory("Loki", 84958))

            awaitItem() shouldBe settledState(
                genreRows = toExpectedGenreRowModels("Loki", 84958),
            )

            presenter.dispatch(CategoryChanged(SearchGenreCategory.Trending))
            setGenreRows(createGenreWithShowsForCategory("Breaking Bad", 1388))

            awaitItem() shouldBe settledState(
                selectedCategory = SearchGenreCategory.Trending,
                genreRows = toExpectedGenreRowModels("Breaking Bad", 1388),
            )
        }
    }

    @Test
    fun `should force a refresh given search is submitted`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()
            fakeSearchRepository.searchCalls shouldBe listOf("loki" to false)

            presenter.dispatch(SearchSubmitted)
            advanceUntilIdle()
            fakeSearchRepository.searchCalls shouldBe listOf("loki" to false, "loki" to true)
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = false)
        }
    }

    @Test
    fun `should discard a submitted fetch given the query is cleared before it completes`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = false)

            fakeSearchRepository.setSearchDelay(1.seconds)
            presenter.dispatch(SearchSubmitted)
            advanceTimeBy(100)
            presenter.dispatch(ClearQuery)
            advanceUntilIdle()

            expectMostRecentItem() shouldBe settledState(genreRows = genreRowModelList(), recentSearches = persistentListOf("loki"))
        }
    }

    @Test
    fun `should expose the repository recent searches while browsing genres`() = runTest {
        fakeSearchRepository.setRecentSearches(listOf("loki", "dark"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            advanceUntilIdle()

            val uiState = expectMostRecentItem().uiState.shouldBeInstanceOf<SearchUiState.BrowsingGenres>()
            uiState.recentSearches shouldBe persistentListOf("loki", "dark")
        }
    }

    @Test
    fun `should save the query given a result is opened`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()
            presenter.dispatch(SearchShowClicked(84958))
            advanceUntilIdle()

            expectMostRecentItem().recentSearches shouldBe persistentListOf("loki")
        }
    }

    @Test
    fun `should save the query given search is submitted and not on every keystroke`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            presenter.dispatch(QueryChanged("lo"))
            presenter.dispatch(QueryChanged("lok"))
            advanceUntilIdle()
            expectMostRecentItem().recentSearches shouldBe persistentListOf()

            presenter.dispatch(SearchSubmitted)
            advanceUntilIdle()
            expectMostRecentItem().recentSearches shouldBe persistentListOf("lok")
        }
    }

    @Test
    fun `should search again given a recent search is clicked`() = runTest {
        fakeSearchRepository.setRecentSearches(listOf("loki"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(RecentSearchClicked("loki"))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "loki"
            state.uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = false)
            fakeSearchRepository.searchCalls shouldBe listOf("loki" to false)
        }
    }

    @Test
    fun `should empty the recent searches given clear is clicked`() = runTest {
        fakeSearchRepository.setRecentSearches(listOf("loki", "dark"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            advanceUntilIdle()

            presenter.dispatch(ClearRecentSearches)
            advanceUntilIdle()

            expectMostRecentItem().recentSearches shouldBe persistentListOf()
        }
    }

    @Test
    fun `should ignore submit given query is below minimum length`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            presenter.dispatch(QueryChanged("l"))
            presenter.dispatch(SearchSubmitted)
            advanceUntilIdle()

            fakeSearchRepository.searchCalls shouldBe emptyList()
            expectMostRecentItem() shouldBe settledState(query = "l", genreRows = genreRowModelList())
        }
    }

    @Test
    fun `should keep previous results while the next query is loading`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = false)

            presenter.dispatch(QueryChanged("loki s"))
            advanceTimeBy(SearchShowState.LOCAL_SUGGESTION_DEBOUNCE.inWholeMilliseconds + 50)
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = true)

            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchEmpty
        }
    }

    @Test
    fun `should show empty state only after the fetch completes given no results`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())

            presenter.dispatch(QueryChanged("nothing"))
            advanceTimeBy(SearchShowState.LOCAL_SUGGESTION_DEBOUNCE.inWholeMilliseconds + 50)
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchLoading

            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchEmpty
        }
    }

    @Test
    fun `should keep results and surface a message given the fetch fails with results present`() = runTest {
        fakeSearchRepository.setSearchError(IllegalStateException("Network error"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.uiState shouldBe SearchUiState.SearchResults(uiModelList(), isUpdating = false)
            state.message.shouldNotBeNull().message shouldBe "Network error"
        }
    }

    @Test
    fun `should not show refreshing given genre rows are stored and the open fetch is running`() = runTest {
        val openPresenter = buildPresenter(repository = GatedGenreRepository(genreRepository, CompletableDeferred()))
        setGenreRows(createGenreWithShowsList())

        openPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()

            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false
        }
    }

    @Test
    fun `should keep initial loading given nothing is stored and the open fetch is running`() = runTest {
        val openPresenter = buildPresenter(repository = GatedGenreRepository(genreRepository, CompletableDeferred()))

        openPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()

            expectMostRecentItem().uiState shouldBe SearchUiState.InitialLoading
        }
    }

    @Test
    fun `should not show refreshing given genre rows are stored and a category change fetch is running`() = runTest {
        val gatedRepository = GatedGenreRepository(genreRepository)
        val categoryPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(createGenreWithShowsList())

        categoryPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false

            val gate = CompletableDeferred<Unit>()
            gatedRepository.setFetchGate(gate)
            categoryPresenter.dispatch(CategoryChanged(SearchGenreCategory.Trending))
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false

            gate.complete(Unit)
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `should show initial loading given no rows are stored for the new category while its fetch runs`() = runTest {
        val gatedRepository = GatedGenreRepository(genreRepository)
        val categoryPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(createGenreWithShowsList())

        categoryPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false

            gatedRepository.setFetchGate(CompletableDeferred())
            categoryPresenter.dispatch(CategoryChanged(SearchGenreCategory.Trending))
            setGenreRows(emptyList())
            runCurrent()

            expectMostRecentItem().uiState shouldBe SearchUiState.InitialLoading
        }
    }

    @Test
    fun `should not show refreshing given a new presenter opens over a stored category and rows while its fetch runs`() = runTest {
        genreRepository.setGenreShowCategory(GenreShowCategory.TRENDING)
        setGenreRows(createGenreWithShowsList())
        val restoredPresenter = buildPresenter(repository = GatedGenreRepository(genreRepository, CompletableDeferred()))

        restoredPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()

            val state = expectMostRecentItem()
            state.selectedCategory shouldBe SearchGenreCategory.Trending
            state.isBrowsingGenresRefreshing() shouldBe false
        }
    }

    @Test
    fun `should surface a message and keep the genre rows given a category change fetch fails`() = runTest {
        val gatedRepository = GatedGenreRepository(genreRepository)
        val categoryPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(createGenreWithShowsList())

        categoryPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false

            val gate = CompletableDeferred<Unit>()
            gate.completeExceptionally(IllegalStateException("Network error"))
            gatedRepository.setFetchGate(gate)
            categoryPresenter.dispatch(CategoryChanged(SearchGenreCategory.Trending))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message.shouldNotBeNull().message shouldBe "Network error"
            state.uiState.shouldBeInstanceOf<SearchUiState.BrowsingGenres>().genreRows shouldBe genreRowModelList()
            logger.recordedErrors.single().throwable.message shouldBe "Network error"
        }
    }

    @Test
    fun `should show refreshing given reload is dispatched while its fetch runs`() = runTest {
        val gatedRepository = GatedGenreRepository(genreRepository)
        val reloadPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(createGenreWithShowsList())

        reloadPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false

            val gate = CompletableDeferred<Unit>()
            gatedRepository.setFetchGate(gate)
            reloadPresenter.dispatch(ReloadShowContent)
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe true

            gate.complete(Unit)
            runCurrent()
            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false
        }
    }

    @Test
    fun `should fetch genre content for the selected category given reload is dispatched`() = runTest {
        genreRepository.setGenreSlugs(listOf("drama"))
        genreRepository.setGenreShowCategory(GenreShowCategory.TRENDING)
        setGenreRows(createGenreWithShowsList())

        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            advanceUntilIdle()
            expectMostRecentItem().selectedCategory shouldBe SearchGenreCategory.Trending
            genreRepository.clearFetchedGenreShowCategories()

            presenter.dispatch(ReloadShowContent)
            advanceUntilIdle()

            expectMostRecentItem().isBrowsingGenresRefreshing() shouldBe false
            genreRepository.fetchedGenreShowCategories() shouldBe listOf(GenreShowCategory.TRENDING)
        }
    }

    @Test
    fun `should surface a message and keep the genre rows given the open fetch fails`() = runTest {
        val gate = CompletableDeferred<Unit>()
        gate.completeExceptionally(IllegalStateException("Network error"))
        val failingPresenter = buildPresenter(repository = GatedGenreRepository(genreRepository, gate))
        setGenreRows(createGenreWithShowsList())

        failingPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message.shouldNotBeNull().message shouldBe "Network error"
            state.uiState.shouldBeInstanceOf<SearchUiState.BrowsingGenres>().genreRows shouldBe genreRowModelList()
            logger.recordedErrors.single().throwable.message shouldBe "Network error"
        }
    }

    @Test
    fun `should show the genre rows given retry is tapped after a fetch failed without rows`() = runTest {
        val gate = CompletableDeferred<Unit>()
        gate.completeExceptionally(IllegalStateException("Network error"))
        val gatedRepository = GatedGenreRepository(genreRepository, gate)
        val failingPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(emptyList())

        failingPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("Network error")

            val reloadGate = CompletableDeferred<Unit>()
            gatedRepository.setFetchGate(reloadGate)
            failingPresenter.dispatch(ReloadShowContent)
            runCurrent()
            expectMostRecentItem().uiState shouldBe SearchUiState.InitialLoading

            setGenreRows(createGenreWithShowsList())
            reloadGate.complete(Unit)
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message shouldBe null
            state.uiState.shouldBeInstanceOf<SearchUiState.BrowsingGenres>()
        }
    }

    @Test
    fun `should show the genre error only while browsing given the genre fetch failed without rows`() = runTest {
        val gate = CompletableDeferred<Unit>()
        gate.completeExceptionally(IllegalStateException("Genre error"))
        val failingPresenter = buildPresenter(repository = GatedGenreRepository(genreRepository, gate))
        setGenreRows(emptyList())

        failingPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            advanceUntilIdle()

            failingPresenter.dispatch(QueryChanged("nothing"))
            advanceUntilIdle()
            val searchState = expectMostRecentItem()
            searchState.uiState shouldBe SearchUiState.SearchEmpty
            searchState.message shouldBe null

            fakeSearchRepository.setSearchError(IllegalStateException("Search error"))
            failingPresenter.dispatch(SearchSubmitted)
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("Search error")

            failingPresenter.dispatch(ClearQuery)
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("Genre error")
        }
    }

    @Test
    fun `should not show the error of the old category given it fails after the category changed`() = runTest {
        val oldGate = CompletableDeferred<Unit>()
        val gatedRepository = GatedGenreRepository(genreRepository, oldGate)
        val categoryPresenter = buildPresenter(repository = gatedRepository)
        setGenreRows(emptyList())

        categoryPresenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            runCurrent()
            val newGate = CompletableDeferred<Unit>()
            gatedRepository.setFetchGate(newGate)
            categoryPresenter.dispatch(CategoryChanged(SearchGenreCategory.Trending))
            runCurrent()

            oldGate.completeExceptionally(IllegalStateException("Old error"))
            runCurrent()
            expectMostRecentItem().uiState shouldBe SearchUiState.InitialLoading

            newGate.completeExceptionally(IllegalStateException("New error"))
            runCurrent()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("New error")
        }
    }

    @Test
    fun `should not show a search error given the query was cleared before the search failed`() = runTest {
        setGenreRows(emptyList())
        fakeSearchRepository.setSearchError(IllegalStateException("Search error"))
        fakeSearchRepository.setSearchDelay(100.milliseconds)

        presenter.state.test {
            presenter.dispatch(QueryChanged("test"))
            advanceTimeBy(SearchShowState.NETWORK_DEBOUNCE + 50.milliseconds)
            presenter.dispatch(ClearQuery)
            advanceUntilIdle()

            expectMostRecentItem().message shouldBe null
        }
    }

    @Test
    fun `should search again given retry is tapped after a search error`() = runTest {
        fakeSearchRepository.setSearchError(IllegalStateException("Network error"))
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            presenter.dispatch(QueryChanged("test"))
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("Network error")

            fakeSearchRepository.setSearchError(null)
            fakeSearchRepository.setSearchResult("test", createDiscoverShowList())
            presenter.dispatch(ReloadShowContent)
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message shouldBe null
            state.uiState.shouldBeInstanceOf<SearchUiState.SearchResults>()
            state.recentSearches shouldBe emptyList()
            fakeSearchRepository.searchCalls shouldBe listOf("test" to false, "test" to true)
        }
    }

    @Test
    fun `should keep search loading given a submitted search is still running`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            presenter.dispatch(QueryChanged("nothing"))
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchEmpty

            fakeSearchRepository.setSearchDelay(1.seconds)
            presenter.dispatch(SearchSubmitted)
            advanceTimeBy(100)
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchLoading

            advanceTimeBy(800)
            expectNoEvents()

            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchEmpty
        }
    }

    @Test
    fun `should show the error after loading given a submitted search fails`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            presenter.dispatch(QueryChanged("nothing"))
            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchEmpty

            fakeSearchRepository.setSearchError(IllegalStateException("Network error"))
            fakeSearchRepository.setSearchDelay(1.seconds)
            presenter.dispatch(SearchSubmitted)
            advanceTimeBy(100)
            expectMostRecentItem().uiState shouldBe SearchUiState.SearchLoading

            advanceTimeBy(800)
            expectNoEvents()

            advanceUntilIdle()
            expectMostRecentItem().uiState shouldBe SearchUiState.Error("Network error")
        }
    }

    @Test
    fun `should map episode count given the entity carries one`() = runTest {
        presenter.state.test {
            awaitItem() shouldBe SearchShowState.Empty
            setGenreRows(createGenreWithShowsList())
            fakeSearchRepository.setSearchResult("loki", createDiscoverShowList(size = 1).map { it.copy(episodeCount = 12) })

            presenter.dispatch(QueryChanged("loki"))
            advanceUntilIdle()

            expectMostRecentItem().searchResults.single().episodeCount shouldBe 12
        }
    }

    @Test
    fun `should keep the query and the results given the activity restarts`() = runTest {
        fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())
        val instanceKeeper = InstanceKeeperDispatcher()
        searchAndRestart(instanceKeeper, query = "loki")

        buildPresenter(instanceKeeper = instanceKeeper).state.test {
            val restored = awaitItem()
            restored.query shouldBe "loki"
            restored.searchResults shouldBe uiModelList()

            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "loki"
            state.searchResults shouldBe uiModelList()
            state.isUpdating shouldBe false
        }
    }

    @Test
    fun `should show the results of a new query given the activity restarted`() = runTest {
        fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())
        fakeSearchRepository.setSearchResult("severance", createDiscoverShowList(size = 1))
        val instanceKeeper = InstanceKeeperDispatcher()
        searchAndRestart(instanceKeeper, query = "loki")
        val restarted = buildPresenter(instanceKeeper = instanceKeeper)

        restarted.state.test {
            restarted.dispatch(QueryChanged("severance"))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.query shouldBe "severance"
            state.searchResults shouldBe uiModelList(size = 1)
            state.isUpdating shouldBe false
        }
    }

    @Test
    fun `should open a new result with the new navigator given the activity restarted`() = runTest {
        fakeSearchRepository.setSearchResult("severance", listOf(createDiscoverShowList(size = 1).first().copy(showId = 95396)))
        val instanceKeeper = InstanceKeeperDispatcher()
        searchAndRestart(instanceKeeper, query = "loki")
        val newNavigator = TestNavigator()
        val restarted = buildPresenter(instanceKeeper = instanceKeeper, navigator = newNavigator)

        restarted.state.test {
            restarted.dispatch(QueryChanged("severance"))
            advanceUntilIdle()
            val result = expectMostRecentItem().searchResults.single()

            newNavigator.test {
                restarted.dispatch(SearchShowClicked(result.showId))

                awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = 95396)))
            }
        }
    }

    @Test
    fun `should stop loading given the activity restarts while a search runs`() = runTest {
        fakeSearchRepository.setSearchResult("loki", createDiscoverShowList())
        fakeSearchRepository.setSearchDelay(5.seconds)
        val instanceKeeper = InstanceKeeperDispatcher()
        val oldLifecycle = LifecycleRegistry().apply { resume() }
        val oldPresenter = buildPresenter(lifecycle = oldLifecycle, instanceKeeper = instanceKeeper)
        oldPresenter.state.test {
            oldPresenter.dispatch(QueryChanged("loki"))
            advanceTimeBy(1.seconds)
            expectMostRecentItem().isUpdating shouldBe true
        }
        oldLifecycle.destroy()

        buildPresenter(instanceKeeper = instanceKeeper).state.test {
            advanceUntilIdle()

            val state = expectMostRecentItem()
            state.isUpdating shouldBe false
            state.searchResults shouldBe uiModelList()
        }
    }

    private suspend fun TestScope.searchAndRestart(instanceKeeper: InstanceKeeper, query: String) {
        val lifecycle = LifecycleRegistry().apply { resume() }
        val oldPresenter = buildPresenter(lifecycle = lifecycle, instanceKeeper = instanceKeeper)
        oldPresenter.state.test {
            oldPresenter.dispatch(QueryChanged(query))
            advanceUntilIdle()
            expectMostRecentItem().query shouldBe query
        }
        lifecycle.destroy()
    }

    private fun settledState(
        query: String = "",
        genreRows: kotlinx.collections.immutable.ImmutableList<GenreRowModel> = persistentListOf(),
        searchResults: kotlinx.collections.immutable.ImmutableList<ShowItem> = persistentListOf(),
        selectedCategory: SearchGenreCategory = SearchGenreCategory.Popular,
        recentSearches: kotlinx.collections.immutable.ImmutableList<String> = persistentListOf(),
    ) = SearchShowState(
        query = query,
        isRefreshing = false,
        genreRows = genreRows,
        searchResults = searchResults,
        recentSearches = recentSearches,
        selectedCategory = selectedCategory,
        categoryTitle = expectedCategoryTitle,
        categories = expectedCategories,
    )

    private fun buildPresenter(
        lifecycle: LifecycleRegistry = LifecycleRegistry(),
        navigator: Navigator = NoOpNavigator(),
        repository: GenreRepository = genreRepository,
        instanceKeeper: InstanceKeeper = InstanceKeeperDispatcher(),
    ): SearchShowsPresenter = SearchShowsPresenter(
        componentContext = DefaultComponentContext(lifecycle = lifecycle, instanceKeeper = instanceKeeper),
        navigator = navigator,
        searchRepository = fakeSearchRepository,
        genreRepository = repository,
        fetchGenreContentInteractor = FetchGenreContentInteractor(
            repository = repository,
            dispatchers = AppCoroutineDispatchers(
                io = testDispatcher,
                computation = testDispatcher,
                databaseWrite = testDispatcher,
                databaseRead = testDispatcher,
                main = testDispatcher,
            ),
        ),
        errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
        logger = logger,
        mapper = Mapper(
            formatterUtil = FakeFormatterUtil(),
            localizer = fakeLocalizer,
        ),
    )

    private fun SearchShowState.isBrowsingGenresRefreshing(): Boolean =
        uiState.shouldBeInstanceOf<SearchUiState.BrowsingGenres>().isRefreshing

    private suspend fun setGenreRows(list: List<GenreWithShowsEntity>) {
        genreRepository.setGenreWithShowsResult(list)
    }

    private fun createDiscoverShowList(size: Int = LIST_SIZE) = List(size) {
        ShowEntity(
            showId = 84958,
            tmdbId = 84958,
            title = "Loki",
            posterPath = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
            inLibrary = false,
            overview = null,
            status = null,
            voteAverage = null,
        )
    }
        .toImmutableList()

    private fun uiModelList(size: Int = LIST_SIZE) = createDiscoverShowList(size)
        .map {
            ShowItem(
                tmdbId = it.tmdbId,
                showId = it.showId,
                title = it.title,
                posterImageUrl = it.posterPath,
                inLibrary = it.inLibrary,
                overview = it.overview,
                status = it.status,
                voteAverage = it.voteAverage,
                year = it.year,
            )
        }
        .toImmutableList()

    private fun createGenreWithShowsList() = listOf(
        GenreWithShowsEntity(
            genre = TraktGenreEntity(slug = "horror", name = "Horror"),
            shows = List(LIST_SIZE) {
                ShowEntity(
                    showId = 84958,
                    tmdbId = 84958,
                    title = "Loki",
                    posterPath = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    inLibrary = false,
                )
            },
        ),
    )

    private fun genreRowModelList() = listOf(
        GenreRowModel(
            slug = "horror",
            name = "Horror",
            subtitle = fakeLocalizer.getString(StringResourceKey.GenreDescHorror),
            shows = List(LIST_SIZE) {
                ShowItem(
                    tmdbId = 84958,
                    showId = 84958,
                    title = "Loki",
                    posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    inLibrary = false,
                )
            }.toImmutableList(),
        ),
    ).toImmutableList()

    private val expectedCategoryTitle = fakeLocalizer.getString(
        StringResourceKey.LabelGenreCategoryTitle,
    )
    private val expectedCategories = SearchGenreCategory.entries.map { category ->
        val key = when (category) {
            SearchGenreCategory.Popular -> StringResourceKey.LabelGenreCategoryPopular
            SearchGenreCategory.Trending -> StringResourceKey.LabelGenreCategoryTrending
            SearchGenreCategory.TopRated -> StringResourceKey.LabelGenreCategoryTopRated
            SearchGenreCategory.MostWatched -> StringResourceKey.LabelGenreCategoryMostWatched
        }
        CategoryItem(category = category, label = fakeLocalizer.getString(key))
    }.toImmutableList()

    private fun createGenreWithShowsForCategory(title: String, id: Long) = listOf(
        GenreWithShowsEntity(
            genre = TraktGenreEntity(slug = "horror", name = "Horror"),
            shows = List(LIST_SIZE) {
                ShowEntity(
                    showId = id,
                    tmdbId = id,
                    title = title,
                    posterPath = "/poster.jpg",
                    inLibrary = false,
                )
            },
        ),
    )

    private fun toExpectedGenreRowModels(title: String, id: Long) = listOf(
        GenreRowModel(
            slug = "horror",
            name = "Horror",
            subtitle = fakeLocalizer.getString(StringResourceKey.GenreDescHorror),
            shows = List(LIST_SIZE) {
                ShowItem(
                    tmdbId = id,
                    showId = id,
                    title = title,
                    posterImageUrl = "/poster.jpg",
                    inLibrary = false,
                )
            }.toImmutableList(),
        ),
    ).toImmutableList()

    companion object {
        const val LIST_SIZE = 5
    }
}

private class GatedGenreRepository(
    delegate: GenreRepository,
    private var fetchGate: CompletableDeferred<Unit>? = null,
) : GenreRepository by delegate {

    fun setFetchGate(gate: CompletableDeferred<Unit>) {
        fetchGate = gate
    }

    override suspend fun fetchTraktGenres(forceRefresh: Boolean) {
        fetchGate?.await()
    }
}
