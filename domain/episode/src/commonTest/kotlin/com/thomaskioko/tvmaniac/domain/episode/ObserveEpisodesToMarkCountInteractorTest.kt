package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.episodes.api.EpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import com.thomaskioko.tvmaniac.episodes.testing.ObserveUnwatchedCountCall
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObserveEpisodesToMarkCountInteractorTest {
    private val episodeRepository = FakeEpisodeRepository()

    private val interactor = ObserveEpisodesToMarkCountInteractor(
        episodeRepository = episodeRepository,
    )

    @Test
    fun `should count the episodes of all seasons given a show`() = runTest {
        episodeRepository.setUnwatchedCountInPreviousSeasons(4L)

        interactor(SHOW_ID)

        interactor.flow.first() shouldBe 4L
        episodeRepository.lastObserveUnwatchedCountCall shouldBe ObserveUnwatchedCountCall(
            showId = SHOW_ID,
            seasonNumber = EpisodeRepository.ALL_SEASONS,
        )
    }

    private companion object {
        private const val SHOW_ID = 1L
    }
}
