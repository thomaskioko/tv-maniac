package com.thomaskioko.tvmaniac.domain.showdetails

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.recommendedshows.testing.FakeRecommendedShowsRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.RecommendedShows
import com.thomaskioko.tvmaniac.db.TmdbId
import com.thomaskioko.tvmaniac.domain.showdetails.model.Show
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class ObserveRecommendedShowsInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val recommendedShowsRepository = FakeRecommendedShowsRepository()
    private lateinit var interactor: ObserveRecommendedShowsInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = ObserveRecommendedShowsInteractor(
            recommendedShowsRepository = recommendedShowsRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should emit mapped show list given recommended shows data`() = runTest {
        recommendedShowsRepository.setObserveRecommendedShows(
            listOf(
                RecommendedShows(
                    show_id = Id<TmdbId>(84958L),
                    name = "Recommended Show",
                    poster_path = "/poster.jpg",
                    backdrop_path = "/backdrop.jpg",
                    parent_tmdb_id = Id<TmdbId>(12345L),
                    in_library = 0L,
                ),
            ),
        )
        interactor(84958L)

        interactor.flow.test {
            awaitItem() shouldBe listOf(
                Show(
                    showId = 84958L,
                    title = "Recommended Show",
                    posterImageUrl = "/poster.jpg",
                    backdropImageUrl = "/backdrop.jpg",
                    isInLibrary = false,
                ),
            )
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit empty list given no recommended shows`() = runTest {
        recommendedShowsRepository.setObserveRecommendedShows(emptyList())
        interactor(84958L)

        interactor.flow.test {
            awaitItem() shouldBe emptyList()
            cancelAndConsumeRemainingEvents()
        }
    }
}
