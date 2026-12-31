package com.thomaskioko.tvmaniac.domain.episode

import app.cash.turbine.test
import com.thomaskioko.tvmaniac.core.view.InvokeStarted
import com.thomaskioko.tvmaniac.core.view.InvokeSuccess
import com.thomaskioko.tvmaniac.episodes.testing.FakeEpisodeRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class MarkEpisodeWatchedInteractorTest {
    private val episodeRepository = FakeEpisodeRepository()

    private val episodeMarkEvents = DefaultEpisodeMarkEvents()

    private val interactor = MarkEpisodeWatchedInteractor(
        episodeRepository = episodeRepository,
        episodeMarkEvents = episodeMarkEvents,
    )

    private val params = MarkEpisodeWatchedParams(
        showId = 84958,
        episodeId = 123456,
        seasonNumber = 1,
        episodeNumber = 5,
    )

    @Test
    fun `should send marked before the save ends given one episode is marked`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { awaitCancellation() }

        episodeMarkEvents.events.test {
            val save = launch { interactor.executeSync(params) }
            runCurrent()

            awaitItem() shouldBe EpisodeMarkEvent.Marked(showId = 84958, episodeId = 123456)
            expectNoEvents()

            save.cancel()
            runCurrent()

            awaitItem() shouldBe EpisodeMarkEvent.Failed(showId = 84958, episodeId = 123456)
        }
    }

    @Test
    fun `should send saved given the episode is stored`() = runTest {
        episodeMarkEvents.events.test {
            interactor.executeSync(params)

            awaitItem() shouldBe EpisodeMarkEvent.Marked(showId = 84958, episodeId = 123456)
            awaitItem() shouldBe EpisodeMarkEvent.Saved(showId = 84958, episodeId = 123456)
            expectNoEvents()
        }
    }

    @Test
    fun `should send nothing given the earlier episodes are marked too`() = runTest {
        episodeMarkEvents.events.test {
            interactor.executeSync(params.copy(markPreviousEpisodes = true))

            expectNoEvents()
        }
    }

    @Test
    fun `should send failed and throw the error given the save fails`() = runTest {
        episodeRepository.setMarkEpisodeWatchedBehavior { throw IllegalStateException("save failed") }

        episodeMarkEvents.events.test {
            shouldThrow<IllegalStateException> { interactor.executeSync(params) }

            awaitItem() shouldBe EpisodeMarkEvent.Marked(showId = 84958, episodeId = 123456)
            awaitItem() shouldBe EpisodeMarkEvent.Failed(showId = 84958, episodeId = 123456)
        }
    }

    @Test
    fun `should mark episode as watched successfully`() = runTest {
        val params = MarkEpisodeWatchedParams(
            showId = 84958,
            episodeId = 123456,
            seasonNumber = 1,
            episodeNumber = 5,
        )

        interactor(params).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }
    }

    @Test
    fun `should handle multiple episodes being marked as watched`() = runTest {
        val episode1 = MarkEpisodeWatchedParams(
            showId = 84958,
            episodeId = 123456,
            seasonNumber = 1,
            episodeNumber = 1,
        )

        val episode2 = MarkEpisodeWatchedParams(
            showId = 84958,
            episodeId = 123457,
            seasonNumber = 1,
            episodeNumber = 2,
        )

        interactor(episode1).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }

        interactor(episode2).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }
    }

    @Test
    fun `should complete successfully when marking episode from different season`() = runTest {
        val params = MarkEpisodeWatchedParams(
            showId = 84958,
            episodeId = 123456,
            seasonNumber = 2,
            episodeNumber = 3,
        )

        interactor(params).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }
    }

    @Test
    fun `should handle episodes from different shows`() = runTest {
        val lokiEpisode = MarkEpisodeWatchedParams(
            showId = 84958,
            episodeId = 123456,
            seasonNumber = 1,
            episodeNumber = 1,
        )

        val lazarusEpisode = MarkEpisodeWatchedParams(
            showId = 1232,
            episodeId = 789012,
            seasonNumber = 1,
            episodeNumber = 1,
        )

        interactor(lokiEpisode).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }

        interactor(lazarusEpisode).test {
            awaitItem() shouldBe InvokeStarted
            awaitItem() shouldBe InvokeSuccess
            awaitComplete()
        }
    }
}
