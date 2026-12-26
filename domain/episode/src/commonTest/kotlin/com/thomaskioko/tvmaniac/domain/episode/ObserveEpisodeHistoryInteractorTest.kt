package com.thomaskioko.tvmaniac.domain.episode

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.episodes.api.model.EpisodeWatch
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

internal class ObserveEpisodeHistoryInteractorTest {

    private val episodeRepository = FakeEpisodeRepository()
    private val interactor = ObserveEpisodeHistoryInteractor(episodeRepository)

    private val firstWatch = EpisodeWatch(id = "watch-1", watchedAt = 1_700_000_000_000L, isRewatch = false)
    private val rewatch = EpisodeWatch(id = "rewatch-1", watchedAt = 1_800_000_000_000L, isRewatch = true)

    @Test
    fun `should give the watches of the episode given it has watches`() = runTest {
        episodeRepository.setEpisodeWatches(episodeId = 1, watches = listOf(firstWatch))

        interactor(1)

        interactor.flow.test {
            awaitItem() shouldBe listOf(firstWatch)
        }
    }

    @Test
    fun `should give no watches given only another episode is watched`() = runTest {
        episodeRepository.setEpisodeWatches(episodeId = 1, watches = listOf(firstWatch))

        interactor(2)

        interactor.flow.test {
            awaitItem() shouldBe emptyList()
        }
    }

    @Test
    fun `should give the new watches given the history changes`() = runTest {
        episodeRepository.setEpisodeWatches(episodeId = 1, watches = listOf(firstWatch))

        interactor(1)

        interactor.flow.test {
            awaitItem() shouldBe listOf(firstWatch)

            episodeRepository.setEpisodeWatches(episodeId = 1, watches = listOf(rewatch, firstWatch))

            awaitItem() shouldBe listOf(rewatch, firstWatch)
        }
    }
}
