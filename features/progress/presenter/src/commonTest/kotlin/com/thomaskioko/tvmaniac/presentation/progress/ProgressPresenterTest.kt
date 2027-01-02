package com.thomaskioko.tvmaniac.presentation.progress

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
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

class ProgressPresenterTest {

    private val lifecycle = LifecycleRegistry()
    private val testDispatcher = StandardTestDispatcher()
    private val upNext = FakeProgressPage()
    private val upcoming = FakeProgressPage()
    private val calendar = FakeProgressPage()

    private lateinit var presenter: ProgressPresenter

    @BeforeTest
    fun before() {
        Dispatchers.setMain(testDispatcher)
        lifecycle.resume()
        presenter = ProgressPresenter(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            upNextPageFactory = { upNext },
            upcomingPageFactory = { upcoming },
            calendarPageFactory = { calendar },
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should show loading given Up Next is loading`() = runTest {
        upNext.setShowLoadingIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe true
        }
    }

    @Test
    fun `should show loading given Upcoming is loading`() = runTest {
        upcoming.setShowLoadingIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe true
        }
    }

    @Test
    fun `should show loading given Calendar is loading`() = runTest {
        calendar.setShowLoadingIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe true
        }
    }

    @Test
    fun `should hide loading given no tab is loading`() = runTest {
        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe false
        }
    }

    @Test
    fun `should hide loading given every tab finished loading`() = runTest {
        upNext.setShowLoadingIndicator(true)
        upcoming.setShowLoadingIndicator(true)
        calendar.setShowLoadingIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            expectMostRecentItem().isLoading shouldBe true

            upNext.setShowLoadingIndicator(false)
            calendar.setShowLoadingIndicator(false)
            advanceUntilIdle()
            expectNoEvents()

            upcoming.setShowLoadingIndicator(false)
            advanceUntilIdle()

            expectMostRecentItem().isLoading shouldBe false
        }
    }

    @Test
    fun `should keep the selected page given Up Next starts loading`() = runTest {
        presenter.dispatch(ProgressAction.SelectPage(index = 1))
        upNext.setShowLoadingIndicator(true)

        presenter.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            state.selectedPage shouldBe 1
            state.isLoading shouldBe true
        }
    }
}
