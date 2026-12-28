package com.thomaskioko.tvmaniac.domain.ratings

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.view.InvokeError
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.data.ratings.testing.FakeRatingsRepository
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshCommunityRatingInteractorTest {
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val ratingsRepository = FakeRatingsRepository()

    private val interactor = RefreshCommunityRatingInteractor(
        showDetailsRepository = showDetailsRepository,
        ratingsRepository = ratingsRepository,
    )

    @Test
    fun `should emit success given community rating is refreshed`() = runTest {
        interactor(RefreshCommunityRatingInteractor.Param(showId = 84958L)).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }
    }

    @Test
    fun `should emit an error and skip the rating given a missing show fails to load`() = runTest {
        showDetailsRepository.setShowStored(false)
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        interactor(RefreshCommunityRatingInteractor.Param(showId = 84958L)).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem().shouldBeInstanceOf<InvokeError>()
            awaitComplete()
        }

        ratingsRepository.refreshedCommunityRatings().shouldBeEmpty()
    }

    @Test
    fun `should wait for the show given it is not saved yet`() = runTest {
        showDetailsRepository.setShowStored(false)

        val refresh = launch { interactor.executeSync(RefreshCommunityRatingInteractor.Param(showId = 84958L)) }
        runCurrent()
        ratingsRepository.refreshedCommunityRatings().shouldBeEmpty()

        showDetailsRepository.setShowStored(true)
        refresh.join()
        ratingsRepository.refreshedCommunityRatings() shouldBe listOf(84958L)
    }
}
