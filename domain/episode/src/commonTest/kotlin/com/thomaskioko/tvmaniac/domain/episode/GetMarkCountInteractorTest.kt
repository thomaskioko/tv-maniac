package com.thomaskioko.tvmaniac.domain.episode

import com.thomaskioko.tvmaniac.episodes.api.WatchedDateTarget
import com.thomaskioko.tvmaniac.episodes.testing.CountEpisodesToMarkCall
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class GetMarkCountInteractorTest {
    private val episodeRepository = FakeEpisodeRepository()

    private val interactor = GetMarkCountInteractor(
        episodeRepository = episodeRepository,
    )

    @Test
    fun `should return the count up to the episode given earlier episodes are marked too`() = runTest {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(
                target = WatchedDateTarget.EPISODE,
                showId = SHOW_ID,
                seasonNumber = 1,
                episodeNumber = 4,
                markPrevious = true,
            ),
            count = 4,
        )

        val count = interactor(
            GetMarkCountInteractor.Param(
                target = WatchedDateTarget.EPISODE,
                showId = SHOW_ID,
                seasonNumber = 1,
                episodeNumber = 4,
                markPrevious = true,
            ),
        )

        count shouldBe 4
    }

    @Test
    fun `should return the count of the season given the target is a season`() = runTest {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(target = WatchedDateTarget.SEASON, showId = SHOW_ID, seasonNumber = 3),
            count = 4,
        )

        val count = interactor(
            GetMarkCountInteractor.Param(target = WatchedDateTarget.SEASON, showId = SHOW_ID, seasonNumber = 3),
        )

        count shouldBe 4
    }

    @Test
    fun `should return the count of the show given the target is a show`() = runTest {
        episodeRepository.setEpisodesToMarkCount(
            call = CountEpisodesToMarkCall(target = WatchedDateTarget.SHOW, showId = SHOW_ID),
            count = 2,
        )

        val count = interactor(GetMarkCountInteractor.Param(target = WatchedDateTarget.SHOW, showId = SHOW_ID))

        count shouldBe 2
    }

    private companion object {
        private const val SHOW_ID = 1L
    }
}
