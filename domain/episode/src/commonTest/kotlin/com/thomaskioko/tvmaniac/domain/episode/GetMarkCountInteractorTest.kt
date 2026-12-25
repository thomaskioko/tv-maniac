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
    fun `should count four given an episode with three unwatched before it`() = runTest {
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
    fun `should count four given a season with two of six episodes watched`() = runTest {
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
    fun `should leave out an episode that has not aired given the whole show is marked`() = runTest {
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
