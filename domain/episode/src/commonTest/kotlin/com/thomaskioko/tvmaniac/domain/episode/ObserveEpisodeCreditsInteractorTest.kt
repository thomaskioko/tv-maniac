package com.thomaskioko.tvmaniac.domain.episode

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.data.cast.api.model.EpisodeCredit
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.db.EpisodeCreditKind
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class ObserveEpisodeCreditsInteractorTest {

    private val castRepository = FakeCastRepository()
    private val interactor = ObserveEpisodeCreditsInteractor(castRepository)

    @Test
    fun `should give the credits of the episode given it has credits`() = runTest {
        val director = EpisodeCredit(
            personId = 66633,
            name = "Vince Gilligan",
            role = "Director",
            kind = EpisodeCreditKind.Crew,
            profilePath = null,
        )
        castRepository.setEpisodeCredits(episodeId = 1, credits = listOf(director))

        interactor(1)

        interactor.flow.test {
            awaitItem() shouldBe listOf(director)
        }
    }

    @Test
    fun `should give no credits given the episode has none`() = runTest {
        val guestStar = EpisodeCredit(
            personId = 115688,
            name = "Carmen Serano",
            role = "Carmen Molina",
            kind = EpisodeCreditKind.GuestStar,
            profilePath = null,
        )
        castRepository.setEpisodeCredits(episodeId = 1, credits = listOf(guestStar))

        interactor(2)

        interactor.flow.test {
            awaitItem() shouldBe emptyList()
        }
    }
}
