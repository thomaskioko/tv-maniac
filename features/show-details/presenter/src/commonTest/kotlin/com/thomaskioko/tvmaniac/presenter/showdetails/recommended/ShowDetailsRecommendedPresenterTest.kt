package com.thomaskioko.tvmaniac.presenter.showdetails.recommended

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.recommendedshows.testing.FakeRecommendedShowsRepository
import com.thomaskioko.tvmaniac.domain.showdetails.FetchRecommendedShowsInteractor
import com.thomaskioko.tvmaniac.domain.showdetails.ObserveRecommendedShowsInteractor
import com.thomaskioko.tvmaniac.navigation.testing.FakeNavigator
import com.thomaskioko.tvmaniac.presenter.showdetails.model.ShowModel
import com.thomaskioko.tvmaniac.presenter.showdetails.recommendedShowList
import com.thomaskioko.tvmaniac.showdetails.nav.ShowDetailsRoute
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

internal class ShowDetailsRecommendedPresenterTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )

    private val recommendedShowsRepository = FakeRecommendedShowsRepository()
    private val navigator = FakeNavigator()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should map recommended shows to state given shows are available`() = runTest {
        recommendedShowsRepository.setObserveRecommendedShows(recommendedShowList)

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.recommendedShows shouldBe listOf(
                ShowModel(
                    showId = 18495L,
                    title = "Loki",
                    posterImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    backdropImageUrl = "/kEl2t3OhXc3Zb9FBh1AuYzRTgZp.jpg",
                    isInLibrary = false,
                ),
            )
            state.isRefreshing shouldBe false
        }
    }

    @Test
    fun `should navigate to show details given recommended show clicked`() = runTest {
        val presenter = buildPresenter()
        testDispatcher.scheduler.advanceUntilIdle()

        presenter.dispatch(ShowDetailsRecommendedShowClicked(showId = 18495L))

        val route = navigator.lastNavigatedRoute
        route.shouldBeInstanceOf<ShowDetailsRoute>()
        route.param.showId shouldBe 18495L
    }

    @Test
    fun `should show an error given the recommended shows fail to load`() = runTest {
        recommendedShowsRepository.setFetchError(IllegalStateException("boom"))

        val presenter = buildPresenter()

        presenter.state.test {
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            state.message?.message shouldBe "boom"
            state.isRefreshing shouldBe false
        }
    }

    private fun buildPresenter(forceRefresh: Boolean = false): ShowDetailsRecommendedPresenter =
        ShowDetailsRecommendedPresenter(
            componentContext = DefaultComponentContext(lifecycle = LifecycleRegistry()),
            showId = SHOW_ID,
            forceRefresh = forceRefresh,
            observeRecommendedShowsInteractor = ObserveRecommendedShowsInteractor(
                recommendedShowsRepository = recommendedShowsRepository,
                dispatchers = dispatchers,
            ),
            fetchRecommendedShowsInteractor = FetchRecommendedShowsInteractor(
                recommendedShowsRepository = recommendedShowsRepository,
                dispatchers = dispatchers,
            ),
            navigator = navigator,
            errorToStringMapper = ErrorToStringMapper { throwable, _ -> throwable.message ?: "Test error" },
            logger = FakeLogger(),
        )

    private companion object {
        private const val SHOW_ID = 84958L
    }
}
