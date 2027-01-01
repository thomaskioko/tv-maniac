package com.thomaskioko.tvmaniac.domain.similarshows

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.similar.testing.FakeSimilarShowsRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class SimilarShowsInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val similarShowsRepository = FakeSimilarShowsRepository()
    private lateinit var interactor: SimilarShowsInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = SimilarShowsInteractor(
            showDetailsRepository = showDetailsRepository,
            similarShowsRepository = similarShowsRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should complete given valid show id`() = runTest {
        interactor.executeSync(SimilarShowsInteractor.Param(id = 84958L))
    }

    @Test
    fun `should complete given force refresh`() = runTest {
        interactor.executeSync(SimilarShowsInteractor.Param(id = 84958L, forceRefresh = true))
    }

    @Test
    fun `should load the similar shows after the show is saved given the show is missing`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)

        val fetch = launch { interactor.executeSync(SimilarShowsInteractor.Param(id = 84958L, forceRefresh = true)) }
        testScheduler.advanceUntilIdle()
        similarShowsRepository.fetchInvocations().shouldBeEmpty()

        showDetailsRepository.setShowStored(true)
        fetch.join()

        val invocation = similarShowsRepository.fetchInvocations().single()
        invocation.showId shouldBe 84958L
        invocation.forceRefresh shouldBe true
    }

    @Test
    fun `should not load the similar shows given a missing show fails to load`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        shouldThrow<IllegalStateException> {
            interactor.executeSync(SimilarShowsInteractor.Param(id = 84958L))
        }

        similarShowsRepository.fetchInvocations().shouldBeEmpty()
    }
}
