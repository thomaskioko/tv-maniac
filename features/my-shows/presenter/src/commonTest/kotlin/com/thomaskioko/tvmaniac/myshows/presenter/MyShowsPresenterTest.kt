package com.thomaskioko.tvmaniac.myshows.presenter

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.i18n.testing.FakeLocalizer
import com.thomaskioko.tvmaniac.subscription.testing.FakeSubscriptionManager
import com.thomaskioko.tvmaniac.watchlistprefs.testing.FakeWatchlistPrefsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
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

    private lateinit var presenter: MyShowsPresenter

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
        presenter = MyShowsPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            localizer = FakeLocalizer(),
            repository = FakeWatchlistPrefsRepository(),
            subscriptionManager = FakeSubscriptionManager(),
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
}
