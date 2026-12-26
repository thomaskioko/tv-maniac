package com.thomaskioko.tvmaniac.domain.showdetails

import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.showdetails.testing.FakeShowDetailsRepository
import com.thomaskioko.tvmaniac.trailers.testing.FakeTrailerRepository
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

class FetchTrailersInteractorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = AppCoroutineDispatchers(
        io = testDispatcher,
        computation = testDispatcher,
        databaseWrite = testDispatcher,
        databaseRead = testDispatcher,
        main = testDispatcher,
    )
    private val showDetailsRepository = FakeShowDetailsRepository()
    private val trailerRepository = FakeTrailerRepository()
    private lateinit var interactor: FetchTrailersInteractor

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        interactor = FetchTrailersInteractor(
            showDetailsRepository = showDetailsRepository,
            trailerRepository = trailerRepository,
            dispatchers = dispatchers,
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should complete given valid show id`() = runTest {
        interactor.executeSync(FetchTrailersInteractor.Param(id = 84958L))
    }

    @Test
    fun `should complete given force refresh`() = runTest {
        interactor.executeSync(FetchTrailersInteractor.Param(id = 84958L, forceRefresh = true))
    }

    @Test
    fun `should load the trailers after the show is saved given the show is missing`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)

        val fetch = launch { interactor.executeSync(FetchTrailersInteractor.Param(id = 84958L, forceRefresh = true)) }
        testScheduler.advanceUntilIdle()
        trailerRepository.fetchInvocations().shouldBeEmpty()

        showDetailsRepository.setShowStored(true)
        fetch.join()

        val invocation = trailerRepository.fetchInvocations().single()
        invocation.showId shouldBe 84958L
        invocation.forceRefresh shouldBe true
    }

    @Test
    fun `should not load the trailers given a missing show fails to load`() = runTest(testDispatcher) {
        showDetailsRepository.setShowStored(false)
        showDetailsRepository.setFetchError(IllegalStateException("offline"))

        shouldThrow<IllegalStateException> {
            interactor.executeSync(FetchTrailersInteractor.Param(id = 84958L))
        }

        trailerRepository.fetchInvocations().shouldBeEmpty()
    }
}
