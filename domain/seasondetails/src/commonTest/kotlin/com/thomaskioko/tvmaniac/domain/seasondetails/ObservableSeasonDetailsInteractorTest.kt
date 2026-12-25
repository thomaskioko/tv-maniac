package com.thomaskioko.tvmaniac.domain.seasondetails

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.data.cast.testing.FakeCastRepository
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.SeasonCast
import com.thomaskioko.tvmaniac.seasondetails.api.SeasonDetailsParam
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import com.thomaskioko.tvmaniac.domain.seasondetails.model.SeasonCast as DomainSeasonCast

class ObservableSeasonDetailsInteractorTest {

    private val castRepository = FakeCastRepository()
    private val interactor = ObservableSeasonDetailsInteractor(
        seasonDetailsRepository = FakeSeasonDetailsRepository(),
        castRepository = castRepository,
    )

    @Test
    fun `should emit mapped cast list given season cast data`() = runTest {
        castRepository.setSeasonCast(
            listOf(
                SeasonCast(
                    cast_id = Id(1L),
                    trakt_id = null,
                    name = "Test Actor",
                    profile_path = "/path.jpg",
                    character_name = "Test Character",
                    episode_count = 12L,
                ),
            ),
        )
        interactor(SeasonDetailsParam(showId = 84958L, seasonId = 1L, seasonNumber = 1L))

        interactor.flow.test {
            awaitItem().cast shouldBe listOf(
                DomainSeasonCast(
                    id = 1L,
                    name = "Test Actor",
                    profilePath = "/path.jpg",
                    characterName = "Test Character",
                    episodeCount = 12L,
                ),
            )
        }
    }
}
