package com.thomaskioko.tvmaniac.domain.ratings

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.data.ratings.api.EpisodeRating
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.followedshows.api.PendingAction
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObserveEpisodeRatingsInteractorTest {
    private val ratingsRepository = FakeRatingsRepository()
    private val interactor = ObserveEpisodeRatingsInteractor(ratingsRepository)

    @Test
    fun `should emit the rating of each episode given only one is rated`() = runTest {
        ratingsRepository.setEpisodeRating(2L, EpisodeRating(userRating = 8, pendingAction = PendingAction.NOTHING))

        interactor(listOf(1L, 2L))

        interactor.flow.test {
            awaitItem() shouldBe mapOf(1L to null, 2L to 8)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `should emit no ratings given no episodes`() = runTest {
        interactor(emptyList())

        interactor.flow.test {
            awaitItem() shouldBe emptyMap()
            cancelAndConsumeRemainingEvents()
        }
    }
}
