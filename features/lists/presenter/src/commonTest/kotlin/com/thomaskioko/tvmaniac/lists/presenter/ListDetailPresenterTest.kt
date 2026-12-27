package com.thomaskioko.tvmaniac.lists.presenter

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeAccountManager
import com.thomaskioko.tvmaniac.accountmanager.testing.FakeProviderFeatures
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import com.thomaskioko.tvmaniac.domain.lists.DeleteListInteractor
import com.thomaskioko.tvmaniac.domain.lists.FetchMissingListShowDetailsInteractor
import com.thomaskioko.tvmaniac.domain.lists.RenameListInteractor
import com.thomaskioko.tvmaniac.domain.lists.SyncListsInteractor
import com.thomaskioko.tvmaniac.domain.lists.ToggleShowInListInteractor
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.lists.api.ListShowItem
import com.thomaskioko.tvmaniac.lists.api.UserListEntity
import com.thomaskioko.tvmaniac.lists.nav.model.ListDetailParam
import com.thomaskioko.tvmaniac.lists.presenter.model.DeleteConfirmation
import com.thomaskioko.tvmaniac.lists.presenter.model.ListShow
import com.thomaskioko.tvmaniac.lists.presenter.model.RemoveConfirmation
import com.thomaskioko.tvmaniac.lists.presenter.model.RenameDialog
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.navigation.testing.NoOpNavigator
import com.thomaskioko.tvmaniac.navigation.testing.TestNavigator
import com.thomaskioko.tvmaniac.navigation.testing.test
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import com.thomaskioko.tvmaniac.showdetails.nav.model.ShowDetailsParam
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class ListDetailPresenterTest {

    private val testDispatcher = StandardTestDispatcher()
    private val listRepository = FakeListRepository()
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val accountManager = FakeAccountManager()
    private val userRepository = FakeUserRepository()
    private var supportsLists = false
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should start with the list name and no shows`() = runTest {
        createPresenter().state.test {
            val initial = awaitItem()

            initial.title shouldBe LIST_NAME
            initial.emptyMessage shouldBe "No shows in this list yet."
            initial.items.shouldBeEmpty()
            initial.removeConfirmation shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should expose the page in the order the repository returns it`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))

        createPresenter().state.test {
            val loaded = awaitUntil { it.items.isNotEmpty() }

            loaded.items shouldBe listOf(
                ListShow(tmdbId = BREAKING_BAD_ID, title = "Breaking Bad", posterUrl = "/breaking-bad.jpg"),
                ListShow(tmdbId = BETTER_CALL_SAUL_ID, title = "Better Call Saul", posterUrl = null),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should ignore a visible item past the end given the list became shorter`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        testDispatcher.scheduler.advanceUntilIdle()

        shouldNotThrowAny { presenter.onItemVisible(index = 1) }
    }

    @Test
    fun `should not load more given the list is empty`() = runTest {
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.loadMore()

        presenter.state.value.items.shouldBeEmpty()
    }

    @Test
    fun `should drop a show from the page given it is removed from the list`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Breaking Bad")
    }

    @Test
    fun `should keep the shows on the page given the new page is still loading`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad()), placeholdersAfter = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Breaking Bad", "Better Call Saul")
    }

    @Test
    fun `should keep the shows on the page given the start of the new page is still loading`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        listRepository.setPagedListShows(PagingData.from(listOf(betterCallSaul(), breakingBad()), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Breaking Bad", "Better Call Saul")
    }

    @Test
    fun `should show the new first show given the start of the page loads later`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        val pages = launch(testDispatcher) {
            Pager(PagingConfig(pageSize = 1, prefetchDistance = 0, initialLoadSize = 2), initialKey = 1) {
                OffsetSource(listOf(breakingBad().copy(name = "Fargo"), breakingBad(), betterCallSaul()))
            }.flow.collect { listRepository.setPagedListShows(it) }
        }
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Fargo", "Breaking Bad", "Better Call Saul")
        pages.cancel()
    }

    @Test
    fun `should keep the shows until the next page given the new page has no loaded shows`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
        val presenter = createPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        listRepository.setPagedListShows(PagingData.from(emptyList(), placeholdersBefore = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Breaking Bad", "Better Call Saul")

        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.state.value.items.map { it.title } shouldBe listOf("Breaking Bad")
    }

    @Test
    fun `should surface the mapped error given the first page fails`() = runTest {
        listRepository.setPagedListShows(
            PagingData.from(
                data = emptyList(),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.Error(RuntimeException("boom")),
                    prepend = LoadState.NotLoading(endOfPaginationReached = true),
                    append = LoadState.NotLoading(endOfPaginationReached = true),
                ),
            ),
        )

        createPresenter().state.test {
            val failed = awaitUntil { it.errorMessage != null }

            failed.errorMessage shouldBe "mapped:boom"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should clear the error message given it is dismissed`() = runTest {
        listRepository.setPagedListShows(
            PagingData.from(
                data = emptyList(),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.Error(RuntimeException("boom")),
                    prepend = LoadState.NotLoading(endOfPaginationReached = true),
                    append = LoadState.NotLoading(endOfPaginationReached = true),
                ),
            ),
        )
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.errorMessage != null }

            presenter.dispatch(ListDetailAction.DismissErrorMessage)

            awaitItem().errorMessage shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should surface the append error given the next page fails`() = runTest {
        listRepository.setPagedListShows(
            PagingData.from(
                data = listOf(breakingBad()),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.NotLoading(endOfPaginationReached = false),
                    prepend = LoadState.NotLoading(endOfPaginationReached = true),
                    append = LoadState.Error(RuntimeException("offline")),
                ),
            ),
        )

        createPresenter().state.test {
            val failed = awaitUntil { it.appendError != null }

            failed.appendError shouldBe "mapped:offline"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should navigate to show details given a show is clicked`() = runTest {
        val navigator = TestNavigator()
        val presenter = createPresenter(navigator = navigator)

        navigator.test {
            presenter.dispatch(ListDetailAction.ShowClicked(BREAKING_BAD_ID))
            awaitNavigateTo(ShowDetailsRoute(ShowDetailsParam(showId = BREAKING_BAD_ID)))
        }
    }

    @Test
    fun `should ask for confirmation naming the show and the list given remove is requested`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.items.isNotEmpty() }

            presenter.dispatch(ListDetailAction.RemoveRequested(BREAKING_BAD_ID))

            awaitItem().removeConfirmation shouldBe RemoveConfirmation(
                tmdbId = BREAKING_BAD_ID,
                title = "Remove from list?",
                message = "Remove Breaking Bad from Comfort watches?",
                confirmLabel = "Remove",
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should toggle the show out of the list and clear the confirmation given remove is confirmed`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.items.isNotEmpty() }
            presenter.dispatch(ListDetailAction.RemoveRequested(BREAKING_BAD_ID))
            awaitUntil { it.removeConfirmation != null }

            presenter.dispatch(ListDetailAction.RemoveConfirmed)

            awaitItem().removeConfirmation shouldBe null
            advanceUntilIdle()
            listRepository.toggledShows() shouldBe listOf(LIST_ID to BREAKING_BAD_ID)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should surface the mapped error and keep it through a page refresh given the removal fails`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        listRepository.setToggleError(RuntimeException("offline"))
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.items.isNotEmpty() }
            presenter.dispatch(ListDetailAction.RemoveRequested(BREAKING_BAD_ID))
            awaitUntil { it.removeConfirmation != null }

            presenter.dispatch(ListDetailAction.RemoveConfirmed)

            val failed = awaitUntil { it.errorMessage != null }
            failed.errorMessage shouldBe "mapped:offline"

            listRepository.setPagedListShows(PagingData.from(listOf(breakingBad(), betterCallSaul())))
            val refreshed = awaitUntil { it.items.size == 2 }
            refreshed.errorMessage shouldBe "mapped:offline"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should clear the confirmation and toggle nothing given remove is dismissed`() = runTest {
        listRepository.setPagedListShows(PagingData.from(listOf(breakingBad())))
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.items.isNotEmpty() }
            presenter.dispatch(ListDetailAction.RemoveRequested(BREAKING_BAD_ID))
            awaitUntil { it.removeConfirmation != null }

            presenter.dispatch(ListDetailAction.RemoveDismissed)

            awaitItem().removeConfirmation shouldBe null
            advanceUntilIdle()
            listRepository.toggledShows().shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should fetch details once for every show without a poster given the page opens`() = runTest {
        listRepository.setTmdbIdsMissingPoster(listOf(BETTER_CALL_SAUL_ID))

        createPresenter()
        advanceUntilIdle()

        showDetailsRepository.fetchInvocations() shouldBe listOf(
            FakeShowDetailsRepository.FetchInvocation(id = BETTER_CALL_SAUL_ID, forceRefresh = false),
        )
    }

    @Test
    fun `should offer refresh given the signed in provider syncs lists`() = runTest {
        supportsLists = true
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)

        createPresenter().state.test {
            awaitUntil { it.canRefresh }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should not offer refresh given no provider is signed in`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.state.value.canRefresh shouldBe false
    }

    @Test
    fun `should pull the lists from the provider given refresh is requested`() = runTest {
        supportsLists = true
        accountManager.setActiveProvider(SyncProviderSource.TRAKT)
        val presenter = createPresenter()

        presenter.state.test {
            awaitUntil { it.canRefresh }

            presenter.dispatch(ListDetailAction.RefreshList)

            awaitUntil { it.isRefreshing }
            awaitUntil { !it.isRefreshing }
            listRepository.fetchUserListsInvocations shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should ignore refresh given the provider does not sync lists`() = runTest {
        val presenter = createPresenter()
        advanceUntilIdle()

        presenter.dispatch(ListDetailAction.RefreshList)
        advanceUntilIdle()

        listRepository.fetchUserListsInvocations shouldBe 0
    }

    @Test
    fun `should navigate back given back is clicked`() = runTest {
        val navigator = TestNavigator()
        val presenter = createPresenter(navigator = navigator)

        navigator.test {
            presenter.dispatch(ListDetailAction.BackClicked)
            awaitNavigateBack()
        }
    }

    @Test
    fun `should show the name the repository holds given the list is renamed elsewhere`() = runTest {
        createPresenter().state.test {
            awaitItem().title shouldBe LIST_NAME

            listRepository.setLists(listOf(listEntity(name = "Cozy nights")))

            awaitUntil { it.title == "Cozy nights" }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should open the rename dialog prefilled with the current name given rename is requested`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)

            val opened = awaitUntil { it.renameDialog != null }

            opened.renameDialog shouldBe RenameDialog(
                title = "Rename list",
                name = LIST_NAME,
                canSave = false,
                saveLabel = "Save",
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should allow saving only given a new name that is not blank`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)
            awaitUntil { it.renameDialog != null }

            presenter.dispatch(ListDetailAction.RenameNameChanged("   "))
            awaitUntil { it.renameDialog?.name == "   " }.renameDialog?.canSave shouldBe false

            presenter.dispatch(ListDetailAction.RenameNameChanged(" $LIST_NAME "))
            awaitUntil { it.renameDialog?.name == " $LIST_NAME " }.renameDialog?.canSave shouldBe false

            presenter.dispatch(ListDetailAction.RenameNameChanged("Cozy nights"))
            awaitUntil { it.renameDialog?.name == "Cozy nights" }.renameDialog?.canSave shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should rename the list with the trimmed name and close the dialog given rename is confirmed`() = runTest {
        listRepository.setLists(listOf(listEntity(name = LIST_NAME)))
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)
            awaitUntil { it.renameDialog != null }
            presenter.dispatch(ListDetailAction.RenameNameChanged(" Cozy nights "))
            awaitUntil { it.renameDialog?.canSave == true }

            presenter.dispatch(ListDetailAction.RenameConfirmed)

            val renamed = awaitUntil { it.title == "Cozy nights" }
            renamed.renameDialog shouldBe null
            renamed.errorMessage shouldBe null
            listRepository.renamedLists() shouldBe listOf(LIST_ID to "Cozy nights")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should show no error and allow another try given the rename is cancelled`() = runTest {
        listRepository.setRenameError(CancellationException("cancelled"))
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)
            awaitUntil { it.renameDialog != null }
            presenter.dispatch(ListDetailAction.RenameNameChanged("Cozy nights"))
            awaitUntil { it.renameDialog?.canSave == true }

            presenter.dispatch(ListDetailAction.RenameConfirmed)
            advanceUntilIdle()

            val cancelled = expectMostRecentItem()
            cancelled.errorMessage shouldBe null
            cancelled.renameDialog?.isSaving shouldBe false

            listRepository.setRenameError(null)
            presenter.dispatch(ListDetailAction.RenameConfirmed)
            awaitUntil { it.renameDialog == null }.errorMessage shouldBe null
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should surface the mapped error and close the dialog given the rename fails`() = runTest {
        listRepository.setRenameError(RuntimeException("boom"))
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)
            awaitUntil { it.renameDialog != null }
            presenter.dispatch(ListDetailAction.RenameNameChanged("Cozy nights"))
            awaitUntil { it.renameDialog?.canSave == true }

            presenter.dispatch(ListDetailAction.RenameConfirmed)

            val failed = awaitUntil { it.errorMessage != null }
            failed.errorMessage shouldBe "mapped:boom"
            failed.renameDialog shouldBe null
            failed.title shouldBe LIST_NAME
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should close the rename dialog and rename nothing given it is dismissed`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.RenameRequested)
            awaitUntil { it.renameDialog != null }

            presenter.dispatch(ListDetailAction.RenameDismissed)

            awaitUntil { it.renameDialog == null }
            listRepository.renamedLists().shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should ask for confirmation naming the list given delete is requested`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.DeleteRequested)

            val asked = awaitUntil { it.deleteConfirmation != null }

            asked.deleteConfirmation shouldBe DeleteConfirmation(
                title = "Delete list?",
                message = "Delete $LIST_NAME? The shows stay in your library.",
                confirmLabel = "Delete",
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should delete the list and navigate back given delete is confirmed`() = runTest {
        val navigator = TestNavigator()
        val presenter = createPresenter(navigator = navigator)

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.DeleteRequested)
            awaitUntil { it.deleteConfirmation != null }

            navigator.test {
                presenter.dispatch(ListDetailAction.DeleteConfirmed)
                awaitNavigateBack()
            }

            awaitUntil { it.deleteConfirmation == null }
            listRepository.deletedListIds() shouldBe listOf(LIST_ID)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should surface the mapped error and stay on the list given the delete fails`() = runTest {
        listRepository.setDeleteError(RuntimeException("boom"))
        val navigator = TestNavigator()
        val presenter = createPresenter(navigator = navigator)

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.DeleteRequested)
            awaitUntil { it.deleteConfirmation != null }

            presenter.dispatch(ListDetailAction.DeleteConfirmed)

            val failed = awaitUntil { it.errorMessage != null }
            failed.errorMessage shouldBe "mapped:boom"
            failed.deleteConfirmation shouldBe null
            navigator.test { expectNoEvents() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `should clear the confirmation and delete nothing given delete is dismissed`() = runTest {
        val presenter = createPresenter()

        presenter.state.test {
            awaitItem()
            presenter.dispatch(ListDetailAction.DeleteRequested)
            awaitUntil { it.deleteConfirmation != null }

            presenter.dispatch(ListDetailAction.DeleteDismissed)

            awaitUntil { it.deleteConfirmation == null }
            listRepository.deletedListIds().shouldBeEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun listEntity(name: String): UserListEntity = UserListEntity(
        id = LIST_ID,
        name = name,
        description = null,
        itemCount = 0,
        createdAt = "2026-01-01T00:00:00Z",
    )

    private suspend fun app.cash.turbine.ReceiveTurbine<ListDetailState>.awaitUntil(
        predicate: (ListDetailState) -> Boolean,
    ): ListDetailState {
        var state = awaitItem()
        while (!predicate(state)) {
            state = awaitItem()
        }
        return state
    }

    private fun createPresenter(navigator: Navigator = NoOpNavigator()): ListDetailPresenter {
        val lifecycle = LifecycleRegistry()
        return ListDetailPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            param = ListDetailParam(listId = LIST_ID, name = LIST_NAME),
            navigator = navigator,
            localizer = FakeLocalizer(),
            listRepository = listRepository,
            toggleShowInListInteractor = ToggleShowInListInteractor(
                repository = listRepository,
                userRepository = userRepository,
                activeProviderFeatures = { FakeProviderFeatures(supportsLists = supportsLists) },
            ),
            fetchMissingListShowDetailsInteractor = FetchMissingListShowDetailsInteractor(
                listRepository = listRepository,
                showDetailsRepository = showDetailsRepository,
                dispatchers = dispatchers,
            ),
            syncListsInteractor = SyncListsInteractor(
                repository = listRepository,
                userRepository = userRepository,
                activeProviderFeatures = { FakeProviderFeatures(supportsLists = supportsLists) },
            ),
            renameListInteractor = RenameListInteractor(
                repository = listRepository,
                userRepository = userRepository,
                activeProviderFeatures = { FakeProviderFeatures(supportsLists = supportsLists) },
            ),
            deleteListInteractor = DeleteListInteractor(
                repository = listRepository,
                userRepository = userRepository,
                activeProviderFeatures = { FakeProviderFeatures(supportsLists = supportsLists) },
            ),
            accountManager = accountManager,
            activeProviderFeatures = { FakeProviderFeatures(supportsLists = supportsLists) },
            errorToStringMapper = { throwable, _ -> "mapped:${throwable.message}" },
            logger = FakeLogger(),
        ).also { lifecycle.resume() }
    }

    private fun breakingBad(): ListShowItem = ListShowItem(
        tmdbId = BREAKING_BAD_ID,
        name = "Breaking Bad",
        posterPath = "/breaking-bad.jpg",
        year = "2008",
    )

    private fun betterCallSaul(): ListShowItem = ListShowItem(
        tmdbId = BETTER_CALL_SAUL_ID,
        name = "Better Call Saul",
        posterPath = null,
        year = "2015",
    )

    private companion object {
        private const val LIST_ID = 7L
        private const val LIST_NAME = "Comfort watches"
        private const val BREAKING_BAD_ID = 1396L
        private const val BETTER_CALL_SAUL_ID = 60059L
    }

    private class OffsetSource(private val shows: List<ListShowItem>) : PagingSource<Int, ListShowItem>() {
        override fun getRefreshKey(state: PagingState<Int, ListShowItem>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ListShowItem> {
            val key = params.key ?: 0
            val start = if (params is LoadParams.Prepend) maxOf(0, key - params.loadSize) else key
            val end = if (params is LoadParams.Prepend) key else minOf(shows.size, key + params.loadSize)
            return LoadResult.Page(
                data = shows.subList(start, end),
                prevKey = start.takeIf { it > 0 },
                nextKey = end.takeIf { it < shows.size },
                itemsBefore = start,
                itemsAfter = shows.size - end,
            )
        }
    }
}
