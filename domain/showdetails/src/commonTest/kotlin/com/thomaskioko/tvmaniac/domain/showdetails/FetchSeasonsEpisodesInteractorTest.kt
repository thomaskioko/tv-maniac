package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.episodes.testing.FakeWatchedEpisodeSyncRepository
import com.thomaskioko.tvmaniac.followedshows.testing.FakeFollowedShowsRepository
import com.thomaskioko.tvmaniac.seasondetails.testing.FakeSeasonDetailsRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FetchSeasonsEpisodesInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        main = testDispatcher,
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
    )
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val seasonDetailsRepository = FakeSeasonDetailsRepository()
    private val watchedEpisodeSyncRepository = FakeWatchedEpisodeSyncRepository()
    private val followedShowsRepository = FakeFollowedShowsRepository()

    private val interactor = FetchSeasonsEpisodesInteractor(
        showDetailsRepository = showDetailsRepository,
        seasonDetailsRepository = seasonDetailsRepository,
        watchedEpisodeSyncRepository = watchedEpisodeSyncRepository,
        followedShowsRepository = followedShowsRepository,
        dispatchers = dispatchers,
    )

    @Test
    fun `should fetch show details and season details and watch status given the show is tracked`() =
        runTest(testDispatcher) {
            followedShowsRepository.setTrackedShowIds(setOf(1388L))

            interactor.executeSync(FetchSeasonsEpisodesInteractor.Param(id = 1388L))

            showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(1388L)
            seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(1388L)
            watchedEpisodeSyncRepository.getSyncedShowIds() shouldBe listOf(1388L)
        }

    @Test
    fun `should fetch only show details given the show is not tracked and has no watched episodes`() =
        runTest(testDispatcher) {
            interactor.executeSync(FetchSeasonsEpisodesInteractor.Param(id = 1388L))

            showDetailsRepository.fetchInvocations().map { it.id } shouldBe listOf(1388L)
            seasonDetailsRepository.getSyncedShowIds().shouldBeEmpty()
            watchedEpisodeSyncRepository.getSyncedShowIds().shouldBeEmpty()
        }

    @Test
    fun `should fetch season details and watch status given an untracked show has a watched episode`() =
        runTest(testDispatcher) {
            watchedEpisodeSyncRepository.setWatchedShowIds(setOf(1388L))

            interactor.executeSync(FetchSeasonsEpisodesInteractor.Param(id = 1388L))

            seasonDetailsRepository.getSyncedShowIds() shouldBe listOf(1388L)
            watchedEpisodeSyncRepository.getSyncedShowIds() shouldBe listOf(1388L)
        }

    @Test
    fun `should force each fetch to refresh given a forced refresh of a tracked show`() = runTest(testDispatcher) {
        followedShowsRepository.setTrackedShowIds(setOf(1388L))

        interactor.executeSync(FetchSeasonsEpisodesInteractor.Param(id = 1388L, forceRefresh = true))

        showDetailsRepository.fetchInvocations().single().forceRefresh shouldBe true
        seasonDetailsRepository.isLastSyncForced() shouldBe true
        watchedEpisodeSyncRepository.wasForceRefreshUsed() shouldBe true
    }

    @Test
    fun `should skip season details and watch status given a forced refresh of an untracked show with no watched episodes`() =
        runTest(testDispatcher) {
            interactor.executeSync(FetchSeasonsEpisodesInteractor.Param(id = 1388L, forceRefresh = true))

            showDetailsRepository.fetchInvocations().single().forceRefresh shouldBe true
            seasonDetailsRepository.getSyncedShowIds().shouldBeEmpty()
            watchedEpisodeSyncRepository.getSyncedShowIds().shouldBeEmpty()
        }
}
