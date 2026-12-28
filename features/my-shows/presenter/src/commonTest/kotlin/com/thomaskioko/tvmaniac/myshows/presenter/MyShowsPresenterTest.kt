package com.thomaskioko.tvmaniac.myshows.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchlistprefs.api.model.WatchlistSortOption
import com.thomaskioko.tvmaniac.watchlistprefs.testing.FakeWatchlistPrefsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class MyShowsPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val continueWatching = FakeMyShowsPage()
    private val startWatching = FakeMyShowsPage()
    private val repository = FakeWatchlistPrefsRepository()
    private val subscriptionManager = FakeSubscriptionManager()

    private lateinit var presenter: MyShowsPresenter

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
        presenter = MyShowsPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            localizer = FakeLocalizer(),
            repository = repository,
            subscriptionManager = subscriptionManager,
            continueWatchingPageFactory = { continueWatching },
            startWatchingPageFactory = { startWatching },
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should show refresh indicator given continue watching is refreshing on the first page`() = runTest {
        continueWatching.setShowRefreshIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().showRefreshIndicator shouldBe true
        }
    }

    @Test
    fun `should hide refresh indicator given only start watching is refreshing on the first page`() = runTest {
        startWatching.setShowRefreshIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().showRefreshIndicator shouldBe false
        }
    }

    @Test
    fun `should show refresh indicator given start watching is refreshing on the second page`() = runTest {
        presenter.dispatch(MyShowsAction.SelectPage(index = 1))
        startWatching.setShowRefreshIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().showRefreshIndicator shouldBe true
        }
    }

    @Test
    fun `should hide refresh indicator given only continue watching is refreshing on the second page`() = runTest {
        presenter.dispatch(MyShowsAction.SelectPage(index = 1))
        continueWatching.setShowRefreshIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().showRefreshIndicator shouldBe false
        }
    }

    @Test
    fun `should send the query to both pages given the query changes`() = runTest {
        presenter.dispatch(MyShowsAction.QueryChanged(query = "lost"))

        continueWatching.getReceivedQueries() shouldBe listOf("lost")
        startWatching.getReceivedQueries() shouldBe listOf("lost")
    }

    @Test
    fun `should clear the query on both pages given search is closed`() = runTest {
        presenter.dispatch(MyShowsAction.ToggleSearch)
        presenter.dispatch(MyShowsAction.QueryChanged(query = "lost"))
        presenter.dispatch(MyShowsAction.ToggleSearch)

        continueWatching.getReceivedQueries() shouldBe listOf("lost", "")
        startWatching.getReceivedQueries() shouldBe listOf("lost", "")
    }

    @Test
    fun `should show the stored list layout given access to list layouts`() = runTest {
        repository.setListStyle(ListStyle.COMPACT)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().listStyle shouldBe MyShowsListStyle.Compact
        }
    }

    @Test
    fun `should show the free layout given the stored layout is premium and access is missing`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = false)
        repository.setListStyle(ListStyle.COMPACT)

        presenter.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.listStyle shouldBe MyShowsListStyle.List
            state.isListStyleLocked shouldBe true
        }
    }

    @Test
    fun `should store the chosen layout given access to list layouts`() = runTest {
        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isListStyleLocked shouldBe false
            presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Detailed))
            advanceUntilIdle()
            expectMostRecentItem().listStyle shouldBe MyShowsListStyle.Detailed
        }
    }

    @Test
    fun `should keep the layout given a premium layout is chosen without access`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = false)

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Compact))
            advanceUntilIdle()
            expectMostRecentItem().listStyle shouldBe MyShowsListStyle.Grid
        }
    }

    @Test
    fun `should store the chosen layout given a free layout is chosen without access`() = runTest {
        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = false)

        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.List))
            advanceUntilIdle()
            expectMostRecentItem().listStyle shouldBe MyShowsListStyle.List
        }
    }

    @Test
    fun `should not store a premium layout given access is denied after the choice`() = runTest {
        subscriptionManager.setAccessUnknown(SubscriptionFeature.ListViewTypes)
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Compact))
        advanceUntilIdle()

        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = false)
        advanceUntilIdle()

        repository.observeListStyle().first() shouldBe ListStyle.GRID
    }

    @Test
    fun `should store a premium layout given access is granted after the choice`() = runTest {
        subscriptionManager.setAccessUnknown(SubscriptionFeature.ListViewTypes)
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Compact))
        advanceUntilIdle()

        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = true)
        advanceUntilIdle()

        repository.observeListStyle().first() shouldBe ListStyle.COMPACT
    }

    @Test
    fun `should store the last chosen layout given a free layout is chosen before access is known`() = runTest {
        subscriptionManager.setAccessUnknown(SubscriptionFeature.ListViewTypes)
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Compact))
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.List))
        advanceUntilIdle()
        repository.observeListStyle().first() shouldBe ListStyle.LIST

        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = true)
        advanceUntilIdle()

        repository.observeListStyle().first() shouldBe ListStyle.LIST
    }

    @Test
    fun `should keep the free layout given access is denied for the premium layout chosen after it`() = runTest {
        subscriptionManager.setAccessUnknown(SubscriptionFeature.ListViewTypes)
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.List))
        presenter.dispatch(MyShowsAction.ChangeListStyle(MyShowsListStyle.Compact))
        advanceUntilIdle()

        subscriptionManager.setAccess(SubscriptionFeature.ListViewTypes, hasAccess = false)
        advanceUntilIdle()

        repository.observeListStyle().first() shouldBe ListStyle.LIST
    }

    @Test
    fun `should show the stored sort order given a sort order is stored`() = runTest {
        repository.setSortOption(WatchlistSortOption.TITLE_DESC)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().sortOption shouldBe MyShowsSortOption.TitleDesc
        }
    }

    @Test
    fun `should store the chosen sort order given a sort order is chosen`() = runTest {
        presenter.state.test {
            advanceUntilIdle()
            presenter.dispatch(MyShowsAction.ChangeSortOption(MyShowsSortOption.ReleasedAsc))
            advanceUntilIdle()
            expectMostRecentItem().sortOption shouldBe MyShowsSortOption.ReleasedAsc
        }
    }
}
